package com.digistudio.exammanta.security

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.provider.Settings
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import com.digistudio.exammanta.data.model.ExamMode
import com.digistudio.exammanta.data.model.NetworkStatus
import com.digistudio.exammanta.data.model.SimulationSettings
import com.digistudio.exammanta.data.repository.ExamRepository

class NetworkMonitor(private val context: Context) {

    fun readHardwareNetworkState(): HardwareNetworkSnapshot {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val allNetworks = cm.allNetworks

        var wifiConnected = false
        var cellularInternetConnected = false
        var internetValidated = false

        fun inspectCapabilities(caps: NetworkCapabilities?) {
            if (caps == null) return
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                wifiConnected = true
            }
            // Ignore VoLTE / IMS / MMS / Emergency cellular bearers that have no public INTERNET capability
            if (isCellularInternetTransport(caps)) {
                cellularInternetConnected = true
            }
            if (caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            ) {
                internetValidated = true
            }
        }

        for (network in allNetworks) {
            inspectCapabilities(cm.getNetworkCapabilities(network))
        }

        // Also check activeNetwork as backup
        inspectCapabilities(cm.activeNetwork?.let { cm.getNetworkCapabilities(it) })

        val isDataEnabledOnSim = readDefaultMobileDataSetting(context)

        return HardwareNetworkSnapshot(
            wifiConnected = wifiConnected,
            cellularConnected = cellularInternetConnected,
            cellularDataSettingOn = isDataEnabledOnSim,
            internetValidated = internetValidated,
        )
    }

    private fun isCellularInternetTransport(caps: NetworkCapabilities): Boolean {
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_RESTRICTED)
    }

    private fun readDefaultMobileDataSetting(context: Context): Boolean {
        // 1. Global mobile_data setting (handles Quick Settings off cleanly on Dual-SIM OEMs like MIUI/HyperOS)
        val globalMobileData = runCatching {
            Settings.Global.getInt(context.contentResolver, "mobile_data", -1)
        }.getOrDefault(-1)

        if (globalMobileData == 0) {
            return false
        }

        // 2. Check the active default data subscription specifically (avoids false positives from inactive SIM slot)
        val defaultDataSubId = runCatching {
            SubscriptionManager.getDefaultDataSubscriptionId()
        }.getOrDefault(SubscriptionManager.INVALID_SUBSCRIPTION_ID)

        if (defaultDataSubId != SubscriptionManager.INVALID_SUBSCRIPTION_ID) {
            val subMobileData = runCatching {
                Settings.Global.getInt(context.contentResolver, "mobile_data$defaultDataSubId", -1)
            }.getOrDefault(-1)
            if (subMobileData == 0) return false
            if (subMobileData == 1) return true
        }

        val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
        if (tm != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val scopedTm = if (defaultDataSubId != SubscriptionManager.INVALID_SUBSCRIPTION_ID) {
                runCatching { tm.createForSubscriptionId(defaultDataSubId) }.getOrNull() ?: tm
            } else {
                tm
            }
            val enabledByTm = runCatching { scopedTm.isDataEnabled }.getOrNull()
            if (enabledByTm != null) {
                return enabledByTm
            }
        }

        return globalMobileData == 1
    }

    suspend fun evaluateConnectivity(
        mode: ExamMode,
        targetMoodleUrl: String,
        simulation: SimulationSettings,
        repository: ExamRepository,
    ): NetworkStatus {
        if (simulation.enabled) {
            val reachable = simulation.serverReachable &&
                ((mode == ExamMode.OFFLINE_LAN && simulation.wifiEnabled) ||
                    (mode == ExamMode.ONLINE_INTERNET && (simulation.wifiEnabled || simulation.cellularEnabled) && simulation.internetValidated))
            val diagnostic = buildDiagnosticMessage(
                mode = mode,
                wifi = simulation.wifiEnabled,
                cellular = simulation.cellularEnabled,
                internet = simulation.internetValidated,
                reachable = reachable,
                latency = if (reachable) 18L else null,
                isSimulated = true,
            )
            return NetworkStatus(
                wifiConnected = simulation.wifiEnabled,
                wifiName = if (simulation.wifiEnabled) "MAN-MOJOKERTO-CBT (Sim)" else null,
                cellularConnected = simulation.cellularEnabled,
                internetValidated = simulation.internetValidated,
                serverReachable = reachable,
                serverLatencyMs = if (reachable) 18L else null,
                serverHttpCode = if (reachable) 200 else null,
                isChecking = false,
                isSimulated = true,
                lastCheckedAt = System.currentTimeMillis(),
                diagnosticMessage = diagnostic,
            )
        }

        val hw = readHardwareNetworkState()
        val cellularDetected = hw.cellularConnected || hw.cellularDataSettingOn
        val probe = repository.probeMoodleServer(targetMoodleUrl)

        val diagnostic = buildDiagnosticMessage(
            mode = mode,
            wifi = hw.wifiConnected,
            cellular = cellularDetected,
            internet = hw.internetValidated,
            reachable = probe.reachable,
            latency = probe.latencyMs,
            isSimulated = false,
        )

        return NetworkStatus(
            wifiConnected = hw.wifiConnected,
            wifiName = if (hw.wifiConnected) "Wi-Fi Terhubung" else null,
            cellularConnected = cellularDetected,
            internetValidated = hw.internetValidated,
            serverReachable = probe.reachable,
            serverLatencyMs = probe.latencyMs,
            serverHttpCode = probe.httpCode,
            isChecking = false,
            isSimulated = false,
            lastCheckedAt = System.currentTimeMillis(),
            diagnosticMessage = diagnostic,
        )
    }

    private fun buildDiagnosticMessage(
        mode: ExamMode,
        wifi: Boolean,
        cellular: Boolean,
        internet: Boolean,
        reachable: Boolean,
        latency: Long?,
        isSimulated: Boolean,
    ): String {
        val prefix = if (isSimulated) "[Simulasi] " else ""
        return when (mode) {
            ExamMode.OFFLINE_LAN -> when {
                cellular -> "${prefix}PERINGATAN: Paket Data Seluler terdeteksi aktif! Matikan Paket Data sebelum masuk server lokal."
                !wifi -> "${prefix}Wi-Fi belum terhubung ke jaringan server lokal sekolah."
                !reachable -> "${prefix}Wi-Fi aktif, namun server Moodle lokal tidak merespons."
                else -> "${prefix}Siap ujian lokal! Wi-Fi aktif, Paket Data nonaktif, server merespons (${latency ?: 0} ms)."
            }
            ExamMode.ONLINE_INTERNET -> when {
                !wifi && !cellular -> "${prefix}Tidak ada koneksi Wi-Fi maupun Paket Data seluler yang aktif."
                !internet -> "${prefix}Jaringan terhubung, tetapi tidak ada akses internet tervalidasi."
                !reachable -> "${prefix}Internet aktif, namun server Moodle Online belum merespons."
                else -> "${prefix}Siap ujian online! Koneksi internet & server Moodle aktif (${latency ?: 0} ms)."
            }
        }
    }
}

data class HardwareNetworkSnapshot(
    val wifiConnected: Boolean,
    val cellularConnected: Boolean,
    val cellularDataSettingOn: Boolean,
    val internetValidated: Boolean,
)
