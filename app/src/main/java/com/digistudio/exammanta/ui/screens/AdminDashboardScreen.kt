package com.digistudio.exammanta.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Report
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.digistudio.exammanta.data.local.CheatLogEntity
import com.digistudio.exammanta.data.local.StudentEntity
import com.digistudio.exammanta.data.model.SchoolConfig
import com.digistudio.exammanta.data.repository.SyncOutcome

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    schoolConfig: SchoolConfig,
    students: List<StudentEntity>,
    cheatLogs: List<CheatLogEntity>,
    isSyncing: Boolean,
    syncOutcome: SyncOutcome?,
    exportedBundleJson: String?,
    exportedLogsJson: String?,
    feedbackMessage: String?,
    onClearFeedback: () -> Unit,
    onSaveConfig: (SchoolConfig) -> Unit,
    onUpsertStudent: (StudentEntity) -> Unit,
    onDeleteStudent: (String) -> Unit,
    onImportStudentsCsv: (String) -> Unit,
    onExportLogsJson: () -> Unit,
    onBuildLogsJson: suspend () -> String,
    onImportLogsJson: (String) -> Unit,
    onPullLogsFromServer: () -> Unit,
    onPullLogsQuietly: ((Result<Int>) -> Unit) -> Unit,
    onClearCheatLogs: () -> Unit,
    onSyncNow: () -> Unit,
    onGenerateBundle: () -> Unit,
    onBuildBundleJson: suspend () -> String,
    onApplyBundleJson: (String) -> Unit,
    onNavigateBack: () -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(feedbackMessage) {
        if (!feedbackMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(feedbackMessage)
            onClearFeedback()
        }
    }

    val tabs = listOf(
        "Identitas & URL" to Icons.Rounded.School,
        "Data Murid (${students.size})" to Icons.Rounded.Group,
        "Log Kecurangan (${cheatLogs.size})" to Icons.Rounded.Report,
        "Sinkronisasi" to Icons.Rounded.Sync,
    )

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Panel Admin & Pengawas",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${schoolConfig.schoolName} • Config v${schoolConfig.configVersion}",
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
                        modifier = Modifier.testTag("admin_back_button"),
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            PrimaryScrollableTabRow(
                selectedTabIndex = selectedTab,
                edgePadding = 12.dp,
            ) {
                tabs.forEachIndexed { index, (title, icon) ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title) },
                        icon = { Icon(icon, contentDescription = null) },
                        modifier = Modifier.testTag("admin_tab_$index"),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                        .padding(16.dp)
                        .navigationBarsPadding(),
                ) {
                    when (selectedTab) {
                        0 -> IdentityAndUrlsTab(
                            config = schoolConfig,
                            onSaveConfig = onSaveConfig,
                        )
                        1 -> StudentsManagementTab(
                            students = students,
                            onUpsertStudent = onUpsertStudent,
                            onDeleteStudent = onDeleteStudent,
                            onImportCsv = onImportStudentsCsv,
                        )
                        2 -> CheatLogsMonitoringTab(
                            logs = cheatLogs,
                            students = students,
                            isSyncing = isSyncing,
                            exportedLogsJson = exportedLogsJson,
                            onExportLogsJson = onExportLogsJson,
                            onBuildLogsJson = onBuildLogsJson,
                            onImportLogsJson = onImportLogsJson,
                            onPullLogsFromServer = onPullLogsFromServer,
                            onPullLogsQuietly = onPullLogsQuietly,
                            onClearLogs = onClearCheatLogs,
                        )
                        3 -> CentralSyncTab(
                            config = schoolConfig,
                            isSyncing = isSyncing,
                            syncOutcome = syncOutcome,
                            exportedBundleJson = exportedBundleJson,
                            onSaveEndpoints = { syncUrl, logUrl ->
                                onSaveConfig(
                                    schoolConfig.copy(
                                        syncEndpointUrl = syncUrl,
                                        cheatLogEndpointUrl = logUrl,
                                    )
                                )
                            },
                            onSyncNow = onSyncNow,
                            onGenerateBundle = onGenerateBundle,
                            onBuildBundleJson = onBuildBundleJson,
                            onApplyBundleJson = onApplyBundleJson,
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}
