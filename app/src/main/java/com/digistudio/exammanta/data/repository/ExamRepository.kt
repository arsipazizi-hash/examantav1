package com.digistudio.exammanta.data.repository

import com.digistudio.exammanta.data.local.CheatLogDao
import com.digistudio.exammanta.data.local.CheatLogEntity
import com.digistudio.exammanta.data.local.ConfigDataStore
import com.digistudio.exammanta.data.local.ExamDatabase
import com.digistudio.exammanta.data.local.StudentDao
import com.digistudio.exammanta.data.local.StudentEntity
import com.digistudio.exammanta.data.model.ExamMode
import com.digistudio.exammanta.data.model.GradeLevel
import com.digistudio.exammanta.data.model.SchoolConfig
import com.digistudio.exammanta.data.model.ViolationType
import com.digistudio.exammanta.data.remote.CheatLogBatchPayloadDto
import com.digistudio.exammanta.data.remote.CheatLogUploadDto
import com.digistudio.exammanta.data.remote.ExamSyncService
import com.digistudio.exammanta.data.remote.RemoteExamConfigBundleDto
import com.digistudio.exammanta.data.remote.RemoteMoodleUrlsDto
import com.digistudio.exammanta.data.remote.RemoteStudentDto
import com.digistudio.exammanta.data.remote.ServerProbeResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class SyncOutcome(
    val success: Boolean,
    val message: String,
    val usedLocalFallback: Boolean = false,
    val studentsCount: Int = 0,
    val uploadedLogsCount: Int = 0,
)

class ExamRepository(
    private val studentDao: StudentDao,
    private val cheatLogDao: CheatLogDao,
    private val configDataStore: ConfigDataStore,
    private val syncService: ExamSyncService = ExamSyncService(),
) {

    val schoolConfigFlow: Flow<SchoolConfig> = configDataStore.configFlow
    val studentsFlow: Flow<List<StudentEntity>> = studentDao.observeAllStudents()
    val cheatLogsFlow: Flow<List<CheatLogEntity>> = cheatLogDao.observeAllLogs()

    private val logUploadMutex = Mutex()

    suspend fun ensureSeeded() {
        if (studentDao.countStudents() == 0) {
            studentDao.upsertAll(ExamDatabase.defaultSeedStudents())
        }
    }

    suspend fun findStudentByNis(nis: String): StudentEntity? {
        return studentDao.findByNis(nis.trim())
    }

    suspend fun saveSchoolConfig(config: SchoolConfig) {
        configDataStore.saveConfig(config)
    }

    suspend fun upsertStudent(student: StudentEntity) {
        studentDao.upsertStudent(student)
    }

    suspend fun deleteStudent(nis: String) {
        studentDao.deleteByNis(nis)
    }

    suspend fun importStudentsFromCsv(csvText: String): Int {
        val parsed = StudentImportParser.parseRawContent(csvText)
        if (parsed.isNotEmpty()) {
            studentDao.upsertAll(parsed)
        }
        return parsed.size
    }

    suspend fun logViolation(
        student: StudentEntity,
        type: ViolationType,
        details: String,
        mode: ExamMode,
    ) {
        cheatLogDao.insertLog(
            CheatLogEntity(
                timestamp = System.currentTimeMillis(),
                nis = student.nis,
                studentName = student.name,
                className = student.className,
                roomInfo = student.seatNumber,
                violationType = type.title,
                severity = type.severity,
                details = details,
                examMode = mode.shortLabel,
                synced = false,
            )
        )
    }

    suspend fun clearCheatLogs() {
        cheatLogDao.clearAllLogs()
    }

    suspend fun probeMoodleServer(url: String): ServerProbeResult {
        return syncService.probeServerReachability(url)
    }

    suspend fun exportConfigBundleJson(): String {
        val config = schoolConfigFlow.first()
        val students = studentsFlow.first()
        val bundle = RemoteExamConfigBundleDto(
            configVersion = config.configVersion,
            schoolName = config.schoolName,
            logoUrl = config.logoUri,
            moodleUrls = RemoteMoodleUrlsDto(
                offlineX = config.offlineUrlX,
                offlineXI = config.offlineUrlXI,
                offlineXII = config.offlineUrlXII,
                onlineX = config.onlineUrlX,
                onlineXI = config.onlineUrlXI,
                onlineXII = config.onlineUrlXII,
            ),
            students = students.map {
                RemoteStudentDto(
                    nis = it.nis,
                    name = it.name,
                    gradeLevel = it.gradeLevel,
                    className = it.className,
                    gender = it.gender,
                    seatNumber = it.seatNumber,
                )
            }
        )
        return syncService.serializeConfigBundle(bundle)
    }

    suspend fun applyConfigBundleJson(json: String): Result<Int> {
        val bundle = syncService.parseConfigBundle(json)
            ?: return Result.failure(IllegalArgumentException("Format JSON paket konfigurasi tidak valid"))
        applyRemoteBundle(bundle)
        return Result.success(bundle.students.size)
    }

    suspend fun exportCheatLogsJson(): String {
        val config = schoolConfigFlow.first()
        val logs = cheatLogsFlow.first()
        return syncService.serializeCheatLogBatch(
            CheatLogBatchPayloadDto(
                schoolName = config.schoolName,
                logs = logs.map {
                    CheatLogUploadDto(
                        timestamp = it.timestamp,
                        nis = it.nis,
                        studentName = it.studentName,
                        className = it.className,
                        roomInfo = it.roomInfo,
                        violationType = it.violationType,
                        severity = it.severity,
                        details = it.details,
                        examMode = it.examMode,
                    )
                }
            )
        )
    }

    suspend fun importCheatLogsJson(json: String): Result<Int> {
        val parsed = syncService.parseCheatLogBatch(json)
            ?: return Result.failure(IllegalArgumentException("Format file JSON log pelanggaran tidak valid."))
        val addedCount = mergeImportedCheatLogs(parsed)
        return Result.success(addedCount)
    }

    suspend fun pullCheatLogsFromServer(): Result<Int> {
        val currentConfig = schoolConfigFlow.first()
        return syncService.fetchCheatLogsFromServer(currentConfig.cheatLogEndpointUrl)
            .map { fetched -> mergeImportedCheatLogs(fetched) }
    }

    private suspend fun mergeImportedCheatLogs(incoming: List<CheatLogUploadDto>): Int {
        if (incoming.isEmpty()) return 0
        val existing = cheatLogsFlow.first()
        val seenKeys = existing.mapTo(HashSet()) {
            logDedupeKey(it.timestamp, it.nis, it.violationType, it.details)
        }
        var inserted = 0
        for (item in incoming) {
            val key = logDedupeKey(item.timestamp, item.nis, item.violationType, item.details)
            if (seenKeys.add(key)) {
                cheatLogDao.insertLog(
                    CheatLogEntity(
                        timestamp = item.timestamp,
                        nis = item.nis.trim(),
                        studentName = item.studentName.trim(),
                        className = item.className.trim(),
                        roomInfo = item.roomInfo.trim(),
                        violationType = item.violationType.trim(),
                        severity = item.severity.trim(),
                        details = item.details.trim(),
                        examMode = item.examMode.trim(),
                        synced = true,
                    )
                )
                inserted++
            }
        }
        return inserted
    }

    private fun logDedupeKey(timestamp: Long, nis: String, violationType: String, details: String): String {
        return "$timestamp|${nis.trim()}|${violationType.trim()}|${details.trim()}"
    }

    suspend fun uploadUnsyncedLogsQuietly(): Int = logUploadMutex.withLock {
        val currentConfig = schoolConfigFlow.first()
        val unsyncedLogs = cheatLogDao.getUnsyncedLogs()
        if (unsyncedLogs.isEmpty() || currentConfig.cheatLogEndpointUrl.isBlank()) {
            return@withLock 0
        }
        val uploadResult = syncService.uploadCheatLogs(
            currentConfig.cheatLogEndpointUrl,
            CheatLogBatchPayloadDto(
                schoolName = currentConfig.schoolName,
                logs = unsyncedLogs.map {
                    CheatLogUploadDto(
                        timestamp = it.timestamp,
                        nis = it.nis,
                        studentName = it.studentName,
                        className = it.className,
                        roomInfo = it.roomInfo,
                        violationType = it.violationType,
                        severity = it.severity,
                        details = it.details,
                        examMode = it.examMode,
                    )
                }
            )
        )
        return@withLock if (uploadResult.isSuccess) {
            cheatLogDao.markAsSynced(unsyncedLogs.map { it.id })
            unsyncedLogs.size
        } else {
            0
        }
    }

    suspend fun syncWithRemoteServer(isAutoSync: Boolean = false): SyncOutcome {
        val currentConfig = schoolConfigFlow.first()
        val uploadedCount = uploadUnsyncedLogsQuietly()
        val fetchResult = syncService.fetchRemoteConfig(currentConfig.syncEndpointUrl)

        return fetchResult.fold(
            onSuccess = { bundle ->
                applyRemoteBundle(bundle)
                SyncOutcome(
                    success = true,
                    message = "Sinkronisasi ${if (isAutoSync) "otomatis " else ""}berhasil: versi v${bundle.configVersion}, ${bundle.students.size} data siswa siap.",
                    usedLocalFallback = false,
                    studentsCount = bundle.students.size,
                    uploadedLogsCount = uploadedCount,
                )
            },
            onFailure = {
                val localCount = studentDao.countStudents()
                val fallbackMsg = if (isAutoSync) {
                    "Menggunakan data tersimpan di perangkat ($localCount siswa, v${currentConfig.configVersion})."
                } else {
                    "Sinkronisasi belum terhubung ke server (perangkat sedang offline atau server belum aktif). Menggunakan data lokal ($localCount siswa, v${currentConfig.configVersion})."
                }
                SyncOutcome(
                    success = false,
                    message = fallbackMsg,
                    usedLocalFallback = true,
                    studentsCount = localCount,
                    uploadedLogsCount = uploadedCount,
                )
            }
        )
    }

    private suspend fun applyRemoteBundle(bundle: RemoteExamConfigBundleDto) {
        val current = schoolConfigFlow.first()
        configDataStore.saveConfig(
            current.copy(
                schoolName = bundle.schoolName.ifBlank { current.schoolName },
                logoUri = bundle.logoUrl ?: current.logoUri,
                offlineUrlX = bundle.moodleUrls.offlineX,
                offlineUrlXI = bundle.moodleUrls.offlineXI,
                offlineUrlXII = bundle.moodleUrls.offlineXII,
                onlineUrlX = bundle.moodleUrls.onlineX,
                onlineUrlXI = bundle.moodleUrls.onlineXI,
                onlineUrlXII = bundle.moodleUrls.onlineXII,
                configVersion = bundle.configVersion,
                lastSyncTimestamp = System.currentTimeMillis(),
            )
        )
        if (bundle.students.isNotEmpty()) {
            studentDao.upsertAll(
                bundle.students.map {
                    StudentEntity(
                        nis = it.nis.trim(),
                        name = it.name.trim(),
                        gradeLevel = GradeLevel.fromString(it.gradeLevel).code,
                        className = it.className.trim(),
                        gender = StudentImportParser.normalizeGender(it.gender),
                        seatNumber = it.seatNumber.trim(),
                    )
                }
            )
        }
    }
}
