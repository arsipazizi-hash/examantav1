package com.digistudio.exammanta.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.digistudio.exammanta.data.local.StudentEntity
import com.digistudio.exammanta.data.model.ExamMode
import com.digistudio.exammanta.data.model.GradeLevel
import com.digistudio.exammanta.data.model.NetworkStatus
import com.digistudio.exammanta.data.model.SchoolConfig
import com.digistudio.exammanta.data.model.SimulationSettings
import com.digistudio.exammanta.ui.theme.LocalExamColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConnectivityCheckScreen(
    schoolConfig: SchoolConfig,
    student: StudentEntity,
    selectedMode: ExamMode,
    networkStatus: NetworkStatus,
    simulation: SimulationSettings,
    targetMoodleUrl: String,
    onSelectMode: (ExamMode) -> Unit,
    onCheckConnectivity: () -> Unit,
    onToggleSimulation: (Boolean) -> Unit,
    onUpdateSimulationNetwork: (Boolean, Boolean, Boolean, Boolean) -> Unit,
    onStartExamLockdown: () -> Unit,
    onNavigateBack: () -> Unit,
) {
    val examColors = LocalExamColors.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val grade = GradeLevel.fromString(student.gradeLevel)
    val isReady = networkStatus.isReadyForMode(selectedMode)
    val illegalCellular = networkStatus.hasIllegalCellularInOfflineMode(selectedMode)

    LaunchedEffect(selectedMode) {
        onCheckConnectivity()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onCheckConnectivity()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Pengecekan Konektivitas",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = schoolConfig.schoolName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("connectivity_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Kembali ke Login",
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .padding(16.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Student + Moodle Destination Summary
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "${student.name} • NIS ${student.nis}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Text(
                            text = "${student.className} (${grade.label}) • ${student.gender} • Server Moodle Tersembunyi",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.86f),
                        )
                    }
                }

                // Mode Switcher Chips
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Mode Jaringan Ujian",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            if (maxWidth < 310.dp) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = selectedMode == ExamMode.OFFLINE_LAN,
                                        onClick = { onSelectMode(ExamMode.OFFLINE_LAN) },
                                        label = {
                                            Text(
                                                text = "OFFLINE (LAN Lokal)",
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Router,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("gate_mode_offline"),
                                    )
                                    FilterChip(
                                        selected = selectedMode == ExamMode.ONLINE_INTERNET,
                                        onClick = { onSelectMode(ExamMode.ONLINE_INTERNET) },
                                        label = {
                                            Text(
                                                text = "ONLINE (Internet)",
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Cloud,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("gate_mode_online"),
                                    )
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    FilterChip(
                                        selected = selectedMode == ExamMode.OFFLINE_LAN,
                                        onClick = { onSelectMode(ExamMode.OFFLINE_LAN) },
                                        label = {
                                            Text(
                                                text = "OFFLINE (LAN)",
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Router,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("gate_mode_offline"),
                                    )
                                    FilterChip(
                                        selected = selectedMode == ExamMode.ONLINE_INTERNET,
                                        onClick = { onSelectMode(ExamMode.ONLINE_INTERNET) },
                                        label = {
                                            Text(
                                                text = "ONLINE (Web)",
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Cloud,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("gate_mode_online"),
                                    )
                                }
                            }
                        }
                        Text(
                            text = selectedMode.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Bold Cellular Warning in Offline LAN Mode
                AnimatedVisibility(visible = illegalCellular) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = examColors.alertContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(2.dp, examColors.alert, RoundedCornerShape(18.dp))
                            .testTag("offline_cellular_warning"),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Warning,
                                    contentDescription = "Peringatan Paket Data Aktif",
                                    tint = examColors.alert,
                                    modifier = Modifier.size(28.dp),
                                )
                                Text(
                                    text = "PERINGATAN: MATIKAN PAKET DATA!",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = examColors.alert,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Text(
                                text = "Paket Data Seluler terdeteksi masih menyala. Untuk Mode OFFLINE (Server Lokal LAN), siswa WAJIB mematikan Data Seluler dan hanya terhubung ke Wi-Fi sekolah agar ujian lokal tidak terblokir atau dicatat sebagai pelanggaran.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = examColors.onAlertContainer,
                            )
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS))
                                    }
                                },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = examColors.alert),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Buka Pengaturan Jaringan HP")
                            }
                        }
                    }
                }

                // Live Network Status Indicators Card
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val stackRecheck = maxWidth < 300.dp
                            if (stackRecheck) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "Status Konektivitas Perangkat",
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    OutlinedButton(
                                        onClick = onCheckConnectivity,
                                        enabled = !networkStatus.isChecking,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier.testTag("recheck_connection_button"),
                                    ) {
                                        if (networkStatus.isChecking) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.Refresh,
                                                contentDescription = "Cek Ulang Koneksi",
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Cek Ulang",
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Status Konektivitas Perangkat",
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    OutlinedButton(
                                        onClick = onCheckConnectivity,
                                        enabled = !networkStatus.isChecking,
                                        contentPadding = PaddingValues(
                                            horizontal = 12.dp,
                                            vertical = 8.dp,
                                        ),
                                        modifier = Modifier.testTag("recheck_connection_button"),
                                    ) {
                                        if (networkStatus.isChecking) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.Refresh,
                                                contentDescription = "Cek Ulang Koneksi",
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Cek Ulang",
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }
                        }

                        NetworkIndicatorRow(
                            icon = Icons.Rounded.Wifi,
                            label = "Koneksi Wi-Fi",
                            valueText = if (networkStatus.wifiConnected) {
                                networkStatus.wifiName ?: "Terhubung"
                            } else {
                                "Tidak Terhubung"
                            },
                            isPositive = networkStatus.wifiConnected,
                        )

                        NetworkIndicatorRow(
                            icon = Icons.Rounded.SignalCellularAlt,
                            label = "Paket Data / Seluler",
                            valueText = if (networkStatus.cellularConnected) {
                                if (selectedMode == ExamMode.OFFLINE_LAN) "AKTIF (Harus Dimatikan!)" else "Aktif"
                            } else {
                                if (selectedMode == ExamMode.OFFLINE_LAN) "Nonaktif (Aman)" else "Nonaktif"
                            },
                            isPositive = if (selectedMode == ExamMode.OFFLINE_LAN) {
                                !networkStatus.cellularConnected
                            } else {
                                networkStatus.cellularConnected || networkStatus.wifiConnected
                            },
                        )

                        NetworkIndicatorRow(
                            icon = Icons.Rounded.Dns,
                            label = if (selectedMode == ExamMode.OFFLINE_LAN) {
                                "Keterjangkauan Server Moodle Lokal"
                            } else {
                                "Akses Internet & Server Moodle"
                            },
                            valueText = if (networkStatus.serverReachable) {
                                "Terjangkau (${networkStatus.serverLatencyMs ?: 0} ms)"
                            } else {
                                "Belum Terjangkau"
                            },
                            isPositive = networkStatus.serverReachable,
                        )

                        HorizontalDivider()

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isReady) examColors.verifiedContainer else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = if (isReady) Icons.Rounded.CheckCircle else Icons.Rounded.Error,
                                    contentDescription = null,
                                    tint = if (isReady) examColors.verified else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = networkStatus.diagnosticMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isReady) examColors.onVerifiedContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                // AI Studio Interactive Simulation Testing Panel
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f),
                    ),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Science,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Column {
                                    Text(
                                        text = "Simulator Uji Jaringan (Preview)",
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    Text(
                                        text = "Uji kondisi Wi-Fi, Paket Data, dan server lokal tanpa LAN fisik.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Switch(
                                checked = simulation.enabled,
                                onCheckedChange = onToggleSimulation,
                                modifier = Modifier.testTag("simulation_mode_switch"),
                            )
                        }

                        AnimatedVisibility(visible = simulation.enabled) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                HorizontalDivider()
                                SimToggleRow(
                                    label = "Simulasi Wi-Fi Terhubung",
                                    checked = simulation.wifiEnabled,
                                    onCheckedChange = {
                                        onUpdateSimulationNetwork(
                                            it,
                                            simulation.cellularEnabled,
                                            simulation.internetValidated,
                                            simulation.serverReachable,
                                        )
                                    },
                                    tag = "sim_wifi_switch",
                                )
                                SimToggleRow(
                                    label = "Simulasi Paket Data Seluler Aktif",
                                    checked = simulation.cellularEnabled,
                                    onCheckedChange = {
                                        onUpdateSimulationNetwork(
                                            simulation.wifiEnabled,
                                            it,
                                            simulation.internetValidated,
                                            simulation.serverReachable,
                                        )
                                    },
                                    tag = "sim_cellular_switch",
                                )
                                SimToggleRow(
                                    label = "Simulasi Internet Tervalidasi",
                                    checked = simulation.internetValidated,
                                    onCheckedChange = {
                                        onUpdateSimulationNetwork(
                                            simulation.wifiEnabled,
                                            simulation.cellularEnabled,
                                            it,
                                            simulation.serverReachable,
                                        )
                                    },
                                    tag = "sim_internet_switch",
                                )
                                SimToggleRow(
                                    label = "Simulasi Server Moodle Merespons",
                                    checked = simulation.serverReachable,
                                    onCheckedChange = {
                                        onUpdateSimulationNetwork(
                                            simulation.wifiEnabled,
                                            simulation.cellularEnabled,
                                            simulation.internetValidated,
                                            it,
                                        )
                                    },
                                    tag = "sim_server_switch",
                                )
                            }
                        }
                    }
                }

                // Enter Lockdown Exam Button
                Button(
                    onClick = onStartExamLockdown,
                    enabled = isReady,
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 15.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("start_exam_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isReady) {
                            "Mulai Ujian & Aktifkan Lockdown"
                        } else {
                            "Lengkapi Syarat Koneksi Dahulu"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun NetworkIndicatorRow(
    icon: ImageVector,
    label: String,
    valueText: String,
    isPositive: Boolean,
) {
    val examColors = LocalExamColors.current
    val badgeBg = if (isPositive) examColors.verifiedContainer else examColors.alertContainer
    val badgeFg = if (isPositive) examColors.verified else examColors.alert

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(badgeBg, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = badgeFg,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.labelSmall,
                    color = badgeFg,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = if (isPositive) Icons.Rounded.CheckCircle else Icons.Rounded.Error,
            contentDescription = null,
            tint = badgeFg,
        )
    }
}

@Composable
private fun SimToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag),
        )
    }
}
