package com.digistudio.exammanta

import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.digistudio.exammanta.data.local.ThemeMode
import com.digistudio.exammanta.data.model.ViolationType
import com.digistudio.exammanta.security.LockdownController
import com.digistudio.exammanta.ui.navigation.ExamRoutes
import com.digistudio.exammanta.ui.screens.AdminDashboardScreen
import com.digistudio.exammanta.ui.screens.ConnectivityCheckScreen
import com.digistudio.exammanta.ui.screens.ExamLockdownScreen
import com.digistudio.exammanta.ui.screens.StudentLoginScreen
import com.digistudio.exammanta.ui.theme.ExamGuardTheme
import com.digistudio.exammanta.ui.viewmodel.ExamViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val examViewModel: ExamViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val lockdownBackCallback = object : OnBackPressedCallback(false) {
            override fun handleOnBackPressed() {
                if (examViewModel.sessionState.value.isLockdownActive) {
                    examViewModel.recordViolation(
                        type = ViolationType.BACK_NAVIGATION_ATTEMPT,
                        details = "Siswa mencoba menekan tombol Back untuk keluar dari halaman ujian.",
                    )
                    LockdownController.rehideSystemBars(this@MainActivity)
                }
            }
        }
        onBackPressedDispatcher.addCallback(this, lockdownBackCallback)
        lifecycleScope.launch {
            examViewModel.sessionState.collect { session ->
                lockdownBackCallback.isEnabled = session.isLockdownActive && !session.isProctorDialogOpen
            }
        }

        setContent {
            val themeMode by examViewModel.themeMode.collectAsStateWithLifecycle()
            val isDarkTheme = when (themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            LaunchedEffect(isDarkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(
                        lightScrim = AndroidColor.TRANSPARENT,
                        darkScrim = AndroidColor.TRANSPARENT,
                    ) { isDarkTheme },
                    navigationBarStyle = SystemBarStyle.auto(
                        lightScrim = AndroidColor.TRANSPARENT,
                        darkScrim = AndroidColor.TRANSPARENT,
                    ) { isDarkTheme },
                )
            }

            ExamGuardTheme(darkTheme = isDarkTheme) {
                ExamGuardApp(
                    viewModel = examViewModel,
                    isDarkTheme = isDarkTheme,
                )
            }
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val session = examViewModel.sessionState.value
        if (session.isLockdownActive) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_HOME,
                KeyEvent.KEYCODE_APP_SWITCH,
                KeyEvent.KEYCODE_MENU,
                KeyEvent.KEYCODE_SEARCH,
                KeyEvent.KEYCODE_ASSIST,
                KeyEvent.KEYCODE_VOICE_ASSIST -> {
                    if (event.action == KeyEvent.ACTION_UP) {
                        LockdownController.reassertExamForeground(this)
                    }
                    return true
                }
                KeyEvent.KEYCODE_BACK -> {
                    if (!session.isProctorDialogOpen) {
                        if (event.action == KeyEvent.ACTION_UP) {
                            examViewModel.recordViolation(
                                type = ViolationType.BACK_NAVIGATION_ATTEMPT,
                                details = "Siswa mencoba menekan tombol Back untuk keluar dari halaman ujian.",
                            )
                        }
                        return true
                    }
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        val session = examViewModel.sessionState.value
        if (session.isLockdownActive) {
            examViewModel.recordViolation(
                type = ViolationType.APP_SWITCH_ATTEMPT,
                details = "Terdeteksi tombol tengah (Home) atau perpindahan tugas saat ujian terkunci.",
            )
            LockdownController.reassertExamForeground(this)
            window.decorView.postDelayed({
                val current = examViewModel.sessionState.value
                if (current.isLockdownActive && !current.isProctorDialogOpen) {
                    LockdownController.reassertExamForeground(this)
                }
            }, 120L)
        }
    }

    override fun onPause() {
        super.onPause()
        val session = examViewModel.sessionState.value
        if (session.isLockdownActive && !session.isProctorDialogOpen) {
            LockdownController.keepTaskInFront(this)
        }
    }

    override fun onStop() {
        super.onStop()
        val session = examViewModel.sessionState.value
        if (session.isLockdownActive && !session.isProctorDialogOpen) {
            LockdownController.reassertExamForeground(this)
            window.decorView.postDelayed({
                val current = examViewModel.sessionState.value
                if (current.isLockdownActive && !current.isProctorDialogOpen) {
                    LockdownController.reassertExamForeground(this)
                }
            }, 120L)
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (examViewModel.sessionState.value.isLockdownActive) {
            LockdownController.rehideSystemBars(this)
        }
    }

    override fun finish() {
        if (examViewModel.sessionState.value.isLockdownActive) {
            LockdownController.reassertExamForeground(this)
            return
        }
        super.finish()
    }

    override fun finishAndRemoveTask() {
        if (examViewModel.sessionState.value.isLockdownActive) {
            LockdownController.reassertExamForeground(this)
            return
        }
        super.finishAndRemoveTask()
    }
}

@Composable
fun ExamGuardApp(
    viewModel: ExamViewModel,
    isDarkTheme: Boolean,
) {
    val navController = rememberNavController()
    val schoolConfig by viewModel.schoolConfig.collectAsStateWithLifecycle()
    val students by viewModel.students.collectAsStateWithLifecycle()
    val cheatLogs by viewModel.cheatLogs.collectAsStateWithLifecycle()
    val session by viewModel.sessionState.collectAsStateWithLifecycle()

    NavHost(
        navController = navController,
        startDestination = ExamRoutes.LOGIN,
    ) {
        composable(ExamRoutes.LOGIN) {
            StudentLoginScreen(
                schoolConfig = schoolConfig,
                students = students,
                nisInput = session.nisInput,
                verifiedStudent = session.verifiedStudent,
                selectedMode = session.selectedMode,
                isSyncing = session.isSyncing,
                syncOutcome = session.syncOutcome,
                isDarkTheme = isDarkTheme,
                onToggleTheme = viewModel::setDarkThemeEnabled,
                onNisChange = viewModel::onNisInputChanged,
                onSelectMode = viewModel::selectExamMode,
                onProceedToConnectivity = {
                    if (session.verifiedStudent != null) {
                        navController.navigate(ExamRoutes.CONNECTIVITY)
                    }
                },
                onSyncNow = viewModel::syncWithServer,
                onAutoSyncResume = { viewModel.autoSyncIfDue() },
                onVerifyAdminPassword = viewModel::verifyAdminPassword,
                onOpenAdminDashboard = {
                    navController.navigate(ExamRoutes.ADMIN_DASHBOARD)
                },
            )
        }

        composable(ExamRoutes.CONNECTIVITY) {
            val student = session.verifiedStudent
            LaunchedEffect(student) {
                if (student == null) {
                    navController.popBackStack(ExamRoutes.LOGIN, inclusive = false)
                }
            }
            if (student != null) {
                ConnectivityCheckScreen(
                    schoolConfig = schoolConfig,
                    student = student,
                    selectedMode = session.selectedMode,
                    networkStatus = session.networkStatus,
                    simulation = session.simulation,
                    targetMoodleUrl = viewModel.resolveCurrentMoodleUrl(),
                    onSelectMode = viewModel::selectExamMode,
                    onCheckConnectivity = viewModel::checkConnectivity,
                    onToggleSimulation = viewModel::toggleSimulationMode,
                    onUpdateSimulationNetwork = viewModel::updateSimulationNetwork,
                    onStartExamLockdown = {
                        viewModel.startExamLockdown()
                        navController.navigate(ExamRoutes.EXAM_LOCKDOWN)
                    },
                    onNavigateBack = { navController.popBackStack() },
                )
            }
        }

        composable(ExamRoutes.EXAM_LOCKDOWN) {
            val student = session.verifiedStudent
            LaunchedEffect(student) {
                if (student == null) {
                    navController.popBackStack(ExamRoutes.LOGIN, inclusive = false)
                }
            }
            if (student != null) {
                ExamLockdownScreen(
                    schoolConfig = schoolConfig,
                    student = student,
                    selectedMode = session.selectedMode,
                    targetMoodleUrl = viewModel.resolveCurrentMoodleUrl(),
                    simulation = session.simulation,
                    sessionViolationCount = session.sessionViolationCount,
                    latestViolationAlert = session.latestViolationAlert,
                    isDarkTheme = isDarkTheme,
                    onRecordViolation = { type, details ->
                        viewModel.recordViolation(type, details)
                    },
                    onDismissViolationAlert = viewModel::dismissViolationAlert,
                    onProctorDialogVisibilityChange = viewModel::setProctorDialogOpen,
                    onPeriodicNetworkCheck = viewModel::checkConnectivity,
                    onVerifyProctorPassword = viewModel::verifyProctorExitPassword,
                    onAuthorizedExit = {
                        viewModel.endExamLockdown()
                        navController.popBackStack(ExamRoutes.LOGIN, inclusive = false)
                    },
                )
            }
        }

        composable(ExamRoutes.ADMIN_DASHBOARD) {
            AdminDashboardScreen(
                schoolConfig = schoolConfig,
                students = students,
                cheatLogs = cheatLogs,
                isSyncing = session.isSyncing,
                syncOutcome = session.syncOutcome,
                exportedBundleJson = session.exportedBundleJson,
                exportedLogsJson = session.exportedLogsJson,
                feedbackMessage = session.adminFeedbackMessage,
                onClearFeedback = viewModel::clearAdminFeedback,
                onSaveConfig = viewModel::saveSchoolConfig,
                onUpsertStudent = viewModel::upsertStudent,
                onDeleteStudent = viewModel::deleteStudent,
                onImportStudentsCsv = viewModel::importStudentsCsv,
                onExportLogsJson = viewModel::generateExportLogsJson,
                onBuildLogsJson = viewModel::buildExportLogsJson,
                onImportLogsJson = viewModel::importCheatLogsFromJson,
                onPullLogsFromServer = viewModel::pullCheatLogsFromServer,
                onPullLogsQuietly = viewModel::pullCheatLogsQuietly,
                onClearCheatLogs = viewModel::clearAllCheatLogs,
                onSyncNow = viewModel::syncWithServer,
                onGenerateBundle = viewModel::generateExportBundleJson,
                onBuildBundleJson = viewModel::buildConfigBundleJson,
                onApplyBundleJson = viewModel::importBundleJson,
                onNavigateBack = { navController.popBackStack() },
            )
        }
    }
}
