package com.digistudio.exammanta.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.digistudio.exammanta.data.local.CheatLogEntity
import com.digistudio.exammanta.data.local.ConfigDataStore
import com.digistudio.exammanta.data.local.ExamDatabase
import com.digistudio.exammanta.data.local.StudentEntity
import com.digistudio.exammanta.data.local.ThemeMode
import com.digistudio.exammanta.data.model.ExamMode
import com.digistudio.exammanta.data.model.GradeLevel
import com.digistudio.exammanta.data.model.NetworkStatus
import com.digistudio.exammanta.data.model.SchoolConfig
import com.digistudio.exammanta.data.model.SimulationSettings
import com.digistudio.exammanta.data.model.ViolationAlertPolicy
import com.digistudio.exammanta.data.model.ViolationType
import com.digistudio.exammanta.data.repository.ExamRepository
import com.digistudio.exammanta.data.repository.SyncOutcome
import com.digistudio.exammanta.security.NetworkMonitor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ExamSessionState(
    val nisInput: String = "",
    val verifiedStudent: StudentEntity? = null,
    val selectedMode: ExamMode = ExamMode.OFFLINE_LAN,
    val networkStatus: NetworkStatus = NetworkStatus(),
    val simulation: SimulationSettings = SimulationSettings(),
    val isLockdownActive: Boolean = false,
    val isProctorDialogOpen: Boolean = false,
    val sessionViolationCount: Int = 0,
    val latestViolationAlert: String? = null,
    val syncOutcome: SyncOutcome? = null,
    val isSyncing: Boolean = false,
    val exportedBundleJson: String? = null,
    val exportedLogsJson: String? = null,
    val adminFeedbackMessage: String? = null,
)

class ExamViewModel(application: Application) : AndroidViewModel(application) {

    private val database = ExamDatabase.getInstance(application)
    private val configStore = ConfigDataStore(application)
    private val repository = ExamRepository(
        studentDao = database.studentDao(),
        cheatLogDao = database.cheatLogDao(),
        configDataStore = configStore,
    )
    private val networkMonitor = NetworkMonitor(application)

    val schoolConfig: StateFlow<SchoolConfig> = repository.schoolConfigFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, SchoolConfig())

    val students: StateFlow<List<StudentEntity>> = repository.studentsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val cheatLogs: StateFlow<List<CheatLogEntity>> = repository.cheatLogsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val themeMode: StateFlow<ThemeMode> = configStore.themeModeFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.SYSTEM)

    private val _sessionState = MutableStateFlow(ExamSessionState())
    val sessionState: StateFlow<ExamSessionState> = _sessionState.asStateFlow()

    private var lastAutoSyncAttemptAt: Long = 0L
    private val lastViolationLoggedAt = mutableMapOf<ViolationType, Long>()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            performSync(isAutoSync = true)
        }
        // Automatically re-verify NIS whenever student DB updates
        viewModelScope.launch {
            combine(students, _sessionState) { list, session ->
                val trimmed = session.nisInput.trim()
                if (trimmed.isEmpty()) null else list.firstOrNull { it.nis.equals(trimmed, ignoreCase = true) }
            }.collect { matched ->
                if (_sessionState.value.verifiedStudent != matched) {
                    _sessionState.update { it.copy(verifiedStudent = matched) }
                }
            }
        }
    }

    fun onNisInputChanged(value: String) {
        val cleaned = value.trimStart()
        val matched = students.value.firstOrNull {
            it.nis.equals(cleaned.trim(), ignoreCase = true)
        }
        _sessionState.update {
            it.copy(
                nisInput = cleaned,
                verifiedStudent = matched,
            )
        }
    }

    fun selectExamMode(mode: ExamMode) {
        _sessionState.update { it.copy(selectedMode = mode) }
        checkConnectivity()
    }

    fun setDarkThemeEnabled(enabled: Boolean) {
        viewModelScope.launch {
            configStore.setThemeMode(if (enabled) ThemeMode.DARK else ThemeMode.LIGHT)
        }
    }

    fun toggleSimulationMode(enabled: Boolean) {
        _sessionState.update {
            it.copy(
                simulation = it.simulation.copy(enabled = enabled)
            )
        }
        checkConnectivity()
    }

    fun updateSimulationNetwork(
        wifiEnabled: Boolean = _sessionState.value.simulation.wifiEnabled,
        cellularEnabled: Boolean = _sessionState.value.simulation.cellularEnabled,
        internetValidated: Boolean = _sessionState.value.simulation.internetValidated,
        serverReachable: Boolean = _sessionState.value.simulation.serverReachable,
    ) {
        _sessionState.update {
            it.copy(
                simulation = it.simulation.copy(
                    enabled = true,
                    wifiEnabled = wifiEnabled,
                    cellularEnabled = cellularEnabled,
                    internetValidated = internetValidated,
                    serverReachable = serverReachable,
                )
            )
        }
        checkConnectivity()
    }

    fun resolveCurrentMoodleUrl(): String {
        val student = _sessionState.value.verifiedStudent
        val grade = GradeLevel.fromString(student?.gradeLevel ?: "X")
        return schoolConfig.value.resolveMoodleUrl(grade, _sessionState.value.selectedMode)
    }

    fun checkConnectivity() {
        val targetUrl = resolveCurrentMoodleUrl()
        val mode = _sessionState.value.selectedMode
        val sim = _sessionState.value.simulation

        _sessionState.update {
            it.copy(networkStatus = it.networkStatus.copy(isChecking = true))
        }

        viewModelScope.launch {
            val evaluated = networkMonitor.evaluateConnectivity(
                mode = mode,
                targetMoodleUrl = targetUrl,
                simulation = sim,
                repository = repository,
            )
            _sessionState.update {
                it.copy(networkStatus = evaluated)
            }
            // If currently in lockdown & offline mode and cellular turns on illegally, record violation
            if (_sessionState.value.isLockdownActive && evaluated.hasIllegalCellularInOfflineMode(mode)) {
                recordViolation(
                    type = ViolationType.NETWORK_TAMPERING,
                    details = "Paket data seluler terdeteksi aktif saat mode ujian OFFLINE LAN berlangsung."
                )
            }
        }
    }

    fun startExamLockdown() {
        lastViolationLoggedAt.clear()
        _sessionState.update {
            it.copy(
                isLockdownActive = true,
                isProctorDialogOpen = false,
                sessionViolationCount = 0,
                latestViolationAlert = null,
            )
        }
    }

    fun endExamLockdown() {
        lastViolationLoggedAt.clear()
        _sessionState.update {
            it.copy(
                isLockdownActive = false,
                isProctorDialogOpen = false,
                latestViolationAlert = null,
            )
        }
        viewModelScope.launch {
            repository.uploadUnsyncedLogsQuietly()
        }
    }

    fun setProctorDialogOpen(open: Boolean) {
        _sessionState.update { it.copy(isProctorDialogOpen = open) }
    }

    fun dismissViolationAlert() {
        _sessionState.update { it.copy(latestViolationAlert = null) }
    }

    fun recordViolation(
        type: ViolationType,
        details: String,
        showAlertBanner: Boolean = ViolationAlertPolicy.shouldShowAlertBanner(type),
    ) {
        val student = _sessionState.value.verifiedStudent ?: return
        if (!_sessionState.value.isLockdownActive) return

        val now = System.currentTimeMillis()
        val lastAt = lastViolationLoggedAt[type] ?: 0L
        if (now - lastAt < 1_500L) return
        lastViolationLoggedAt[type] = now

        viewModelScope.launch {
            repository.logViolation(
                student = student,
                type = type,
                details = details,
                mode = _sessionState.value.selectedMode,
            )
            // Attempt immediate real-time push to school LAN/cloud log server
            repository.uploadUnsyncedLogsQuietly()
        }
        _sessionState.update {
            it.copy(
                sessionViolationCount = it.sessionViolationCount + 1,
                latestViolationAlert = if (showAlertBanner) "${type.title}: $details" else it.latestViolationAlert
            )
        }
    }

    fun verifyAdminPassword(password: String): Boolean {
        return com.digistudio.exammanta.data.model.ExamAuthPolicy.verifyAdminAccess(
            input = password,
            config = schoolConfig.value,
        )
    }

    fun verifyProctorExitPassword(password: String): Boolean {
        return com.digistudio.exammanta.data.model.ExamAuthPolicy.verifyProctorExit(
            input = password,
            config = schoolConfig.value,
        )
    }

    fun saveSchoolConfig(config: SchoolConfig) {
        viewModelScope.launch {
            val bumped = config.copy(configVersion = config.configVersion + 1)
            repository.saveSchoolConfig(bumped)
            _sessionState.update {
                it.copy(adminFeedbackMessage = "Konfigurasi sekolah & URL Moodle diperbarui (v${bumped.configVersion}).")
            }
        }
    }

    fun upsertStudent(student: StudentEntity) {
        viewModelScope.launch {
            repository.upsertStudent(student)
            _sessionState.update {
                it.copy(adminFeedbackMessage = "Data siswa ${student.name} (${student.nis}) disimpan.")
            }
        }
    }

    fun deleteStudent(nis: String) {
        viewModelScope.launch {
            repository.deleteStudent(nis)
            _sessionState.update {
                it.copy(adminFeedbackMessage = "Data siswa NIS $nis dihapus.")
            }
        }
    }

    fun importStudentsCsv(csvText: String) {
        viewModelScope.launch {
            val count = repository.importStudentsFromCsv(csvText)
            _sessionState.update {
                it.copy(
                    adminFeedbackMessage = if (count > 0) {
                        "Berhasil mengimpor $count data siswa ke database."
                    } else {
                        "File/teks belum valid. Gunakan CSV (NIS,Nama,Kelas,Jenjang,JenisKelamin,Ruang) atau JSON."
                    }
                )
            }
        }
    }

    fun clearAllCheatLogs() {
        viewModelScope.launch {
            repository.clearCheatLogs()
            _sessionState.update {
                it.copy(adminFeedbackMessage = "Seluruh log pelanggaran telah dibersihkan.")
            }
        }
    }

    fun syncWithServer() {
        viewModelScope.launch {
            performSync(isAutoSync = false)
        }
    }

    fun autoSyncIfDue(minIntervalMs: Long = 30_000L) {
        val now = System.currentTimeMillis()
        if (_sessionState.value.isSyncing || _sessionState.value.isLockdownActive) return
        if (now - lastAutoSyncAttemptAt < minIntervalMs) return
        viewModelScope.launch {
            performSync(isAutoSync = true)
        }
    }

    private suspend fun performSync(isAutoSync: Boolean) {
        if (_sessionState.value.isSyncing) return
        lastAutoSyncAttemptAt = System.currentTimeMillis()
        _sessionState.update {
            it.copy(
                isSyncing = true,
                syncOutcome = if (isAutoSync) it.syncOutcome else null,
            )
        }
        val outcome = repository.syncWithRemoteServer(isAutoSync = isAutoSync)
        _sessionState.update {
            it.copy(
                isSyncing = false,
                syncOutcome = outcome,
            )
        }
    }

    suspend fun buildConfigBundleJson(): String {
        return repository.exportConfigBundleJson()
    }

    fun generateExportBundleJson() {
        viewModelScope.launch {
            val json = repository.exportConfigBundleJson()
            _sessionState.update {
                it.copy(
                    exportedBundleJson = json,
                    adminFeedbackMessage = "Paket JSON konfigurasi & database siswa siap disalin/dibagikan."
                )
            }
        }
    }

    fun importBundleJson(json: String) {
        viewModelScope.launch {
            val res = repository.applyConfigBundleJson(json)
            _sessionState.update {
                it.copy(
                    adminFeedbackMessage = res.fold(
                        onSuccess = { count -> "Paket JSON diterapkan! $count siswa & konfigurasi diperbarui." },
                        onFailure = { err -> err.message ?: "Gagal membaca JSON." }
                    )
                )
            }
        }
    }

    suspend fun buildExportLogsJson(): String {
        return repository.exportCheatLogsJson()
    }

    fun generateExportLogsJson() {
        viewModelScope.launch {
            val json = repository.exportCheatLogsJson()
            _sessionState.update {
                it.copy(
                    exportedLogsJson = json,
                    adminFeedbackMessage = "Laporan JSON log pelanggaran siap diekspor."
                )
            }
        }
    }

    fun importCheatLogsFromJson(rawJson: String) {
        viewModelScope.launch {
            val result = repository.importCheatLogsJson(rawJson)
            _sessionState.update {
                it.copy(
                    adminFeedbackMessage = result.fold(
                        onSuccess = { added ->
                            if (added > 0) {
                                "$added catatan pelanggaran baru berhasil digabung ke HP Admin."
                            } else {
                                "Log valid, tetapi seluruh catatan sudah ada di HP Admin."
                            }
                        },
                        onFailure = { err -> err.message ?: "Gagal membaca file log pelanggaran." }
                    )
                )
            }
        }
    }

    fun pullCheatLogsFromServer() {
        viewModelScope.launch {
            _sessionState.update { it.copy(isSyncing = true) }
            val result = repository.pullCheatLogsFromServer()
            _sessionState.update {
                it.copy(
                    isSyncing = false,
                    adminFeedbackMessage = result.fold(
                        onSuccess = { added ->
                            if (added > 0) {
                                "Berhasil menarik $added log pelanggaran baru dari server sekolah."
                            } else {
                                "Terhubung ke server, tidak ada log pelanggaran baru."
                            }
                        },
                        onFailure = {
                            "Gagal menarik log dari server (server belum terjangkau). Gunakan Impor Log JSON dari HP siswa."
                        }
                    )
                )
            }
        }
    }

    fun pullCheatLogsQuietly(onResult: (Result<Int>) -> Unit = {}) {
        viewModelScope.launch {
            val result = repository.pullCheatLogsFromServer()
            result.onSuccess { added ->
                if (added > 0) {
                    _sessionState.update {
                        it.copy(adminFeedbackMessage = "LIVE: $added pelanggaran baru terdeteksi masuk!")
                    }
                }
            }
            onResult(result)
        }
    }

    fun clearAdminFeedback() {
        _sessionState.update { it.copy(adminFeedbackMessage = null) }
    }
}
