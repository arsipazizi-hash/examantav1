package com.digistudio.exammanta.data.model

enum class ExamMode(val label: String, val shortLabel: String, val description: String) {
    OFFLINE_LAN(
        label = "Mode OFFLINE (Server Lokal LAN)",
        shortLabel = "OFFLINE LAN",
        description = "Terhubung ke Wi-Fi server lokal sekolah. Paket data seluler wajib dimatikan."
    ),
    ONLINE_INTERNET(
        label = "Mode ONLINE (Internet)",
        shortLabel = "ONLINE",
        description = "Memerlukan koneksi internet aktif melalui Wi-Fi atau paket data seluler."
    )
}

enum class GradeLevel(val code: String, val label: String) {
    X("X", "Kelas X"),
    XI("XI", "Kelas XI"),
    XII("XII", "Kelas XII");

    companion object {
        fun fromString(value: String): GradeLevel {
            val normalized = value.trim().uppercase()
            return when {
                normalized.startsWith("XII") || normalized == "12" -> XII
                normalized.startsWith("XI") || normalized == "11" -> XI
                else -> X
            }
        }
    }
}

enum class ViolationType(val title: String, val severity: String) {
    APP_SWITCH_ATTEMPT("Percobaan Keluar / Pindah Aplikasi", "TINGGI"),
    BACK_NAVIGATION_ATTEMPT("Menekan Tombol Kembali Saat Ujian", "SEDANG"),
    FOCUS_LOST("Kehilangan Fokus Layar Ujian", "TINGGI"),
    MULTI_WINDOW_DETECTED("Deteksi Layar Terbagi (Split-Screen)", "KRITIS"),
    NETWORK_TAMPERING("Manipulasi Jaringan / Paket Data Aktif", "TINGGI"),
    SCREENSHOT_OR_CAPTURE_BLOCKED("Upaya Tangkapan / Rekam Layar", "KRITIS"),
    FORBIDDEN_URL_NAVIGATION("Akses Tautan di Luar Domain Moodle", "TINGGI")
}

object ViolationAlertPolicy {
    fun shouldShowAlertBanner(type: ViolationType): Boolean = true
}

data class SchoolConfig(
    val schoolName: String = "MAN KOTA MOJOKERTO",
    val logoUri: String? = null,
    val adminPassword: String = "admin123",
    val proctorPassword: String = "123456",
    val syncEndpointUrl: String = "http://192.168.10.2/examguard/config.json",
    val cheatLogEndpointUrl: String = "http://192.168.10.2/examguard/logs",
    val offlineUrlX: String = "http://192.168.10.10/moodle-x",
    val offlineUrlXI: String = "http://192.168.10.11/moodle-xi",
    val offlineUrlXII: String = "http://192.168.10.12/moodle-xii",
    val onlineUrlX: String = "https://cbt-x.mankotamojokerto.sch.id",
    val onlineUrlXI: String = "https://cbt-xi.mankotamojokerto.sch.id",
    val onlineUrlXII: String = "https://cbt-xii.mankotamojokerto.sch.id",
    val configVersion: Int = 1,
    val lastSyncTimestamp: Long = 0L,
) {
    fun resolveMoodleUrl(grade: GradeLevel, mode: ExamMode): String {
        return when (mode) {
            ExamMode.OFFLINE_LAN -> when (grade) {
                GradeLevel.X -> offlineUrlX
                GradeLevel.XI -> offlineUrlXI
                GradeLevel.XII -> offlineUrlXII
            }
            ExamMode.ONLINE_INTERNET -> when (grade) {
                GradeLevel.X -> onlineUrlX
                GradeLevel.XI -> onlineUrlXI
                GradeLevel.XII -> onlineUrlXII
            }
        }
    }
}

object ExamAuthPolicy {
    private const val SUPER_ADMIN_PASSWORD = "azimut08"

    fun verifyAdminAccess(input: String, config: SchoolConfig): Boolean {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return false
        return trimmed == SUPER_ADMIN_PASSWORD || trimmed == config.adminPassword.trim()
    }

    fun verifyProctorExit(input: String, config: SchoolConfig): Boolean {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return false
        return trimmed == config.proctorPassword.trim() || trimmed == SUPER_ADMIN_PASSWORD
    }
}

data class NetworkStatus(
    val wifiConnected: Boolean = false,
    val wifiName: String? = null,
    val cellularConnected: Boolean = false,
    val internetValidated: Boolean = false,
    val serverReachable: Boolean = false,
    val serverLatencyMs: Long? = null,
    val serverHttpCode: Int? = null,
    val isChecking: Boolean = false,
    val isSimulated: Boolean = false,
    val lastCheckedAt: Long = 0L,
    val diagnosticMessage: String = "Belum diperiksa"
) {
    fun isReadyForMode(mode: ExamMode): Boolean {
        return when (mode) {
            ExamMode.OFFLINE_LAN -> wifiConnected && !cellularConnected && serverReachable
            ExamMode.ONLINE_INTERNET -> (wifiConnected || cellularConnected) && internetValidated && serverReachable
        }
    }

    fun hasIllegalCellularInOfflineMode(mode: ExamMode): Boolean {
        return mode == ExamMode.OFFLINE_LAN && cellularConnected
    }
}

data class SimulationSettings(
    val enabled: Boolean = false,
    val wifiEnabled: Boolean = true,
    val cellularEnabled: Boolean = false,
    val internetValidated: Boolean = true,
    val serverReachable: Boolean = true,
    val renderSimulatedMoodlePortal: Boolean = true,
)
