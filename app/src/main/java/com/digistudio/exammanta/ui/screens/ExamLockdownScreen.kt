package com.digistudio.exammanta.ui.screens

import android.annotation.SuppressLint
import android.app.Activity
import android.net.Uri
import android.os.Message
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.digistudio.exammanta.data.local.StudentEntity
import com.digistudio.exammanta.data.model.ExamMode
import com.digistudio.exammanta.data.model.GradeLevel
import com.digistudio.exammanta.data.model.SchoolConfig
import com.digistudio.exammanta.data.model.SimulationSettings
import com.digistudio.exammanta.data.model.ViolationType
import com.digistudio.exammanta.security.LockdownController
import com.digistudio.exammanta.ui.components.PinAuthorizationDialog
import com.digistudio.exammanta.ui.components.StatusPill
import com.digistudio.exammanta.ui.theme.AlertRed
import com.digistudio.exammanta.ui.theme.LocalExamColors
import kotlinx.coroutines.delay

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ExamLockdownScreen(
    schoolConfig: SchoolConfig,
    student: StudentEntity,
    selectedMode: ExamMode,
    targetMoodleUrl: String,
    simulation: SimulationSettings,
    sessionViolationCount: Int,
    latestViolationAlert: String?,
    isDarkTheme: Boolean,
    onRecordViolation: (ViolationType, String) -> Unit,
    onDismissViolationAlert: () -> Unit,
    onProctorDialogVisibilityChange: (Boolean) -> Unit,
    onPeriodicNetworkCheck: () -> Unit,
    onVerifyProctorPassword: (String) -> Boolean,
    onAuthorizedExit: () -> Unit,
) {
    val examColors = LocalExamColors.current
    val context = LocalContext.current
    val activity = context as? Activity
    val lifecycleOwner = LocalLifecycleOwner.current

    var showExitPinDialog by remember { mutableStateOf(false) }
    var isAuthorizedExiting by remember { mutableStateOf(false) }
    var loadProgress by remember { mutableIntStateOf(0) }
    var webLoadError by remember { mutableStateOf<String?>(null) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var showSimCheatMenu by remember { mutableStateOf(false) }

    LaunchedEffect(showExitPinDialog) {
        onProctorDialogVisibilityChange(showExitPinDialog)
    }

    val allowedHost = remember(targetMoodleUrl) {
        runCatching { Uri.parse(targetMoodleUrl).host.orEmpty() }.getOrDefault("")
    }

    // Enforce FLAG_SECURE, Immersive Sticky Bars, and LockTask
    DisposableEffect(activity) {
        if (activity != null) {
            LockdownController.enableLockdown(activity)
        }
        onDispose {
            onProctorDialogVisibilityChange(false)
            if (activity != null) {
                LockdownController.disableLockdown(activity)
            }
        }
    }

    // Continuously suppress status/navigation bars during exam when focused
    LaunchedEffect(activity, isAuthorizedExiting) {
        while (!isAuthorizedExiting) {
            if (activity != null && activity.hasWindowFocus()) {
                LockdownController.rehideSystemBars(activity)
            }
            delay(1_000L)
        }
    }

    // Observe Lifecycle for App-Switch / Focus Loss / Multi-Window cheat attempts
    DisposableEffect(lifecycleOwner, isAuthorizedExiting, webViewRef) {
        val observer = LifecycleEventObserver { _, event ->
            if (isAuthorizedExiting) return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    webViewRef?.onPause()
                    onRecordViolation(
                        ViolationType.FOCUS_LOST,
                        "Layar ujian kehilangan fokus (kemungkinan membuka panel notifikasi/recent apps)."
                    )
                }
                Lifecycle.Event.ON_STOP -> {
                    onRecordViolation(
                        ViolationType.APP_SWITCH_ATTEMPT,
                        "Siswa meninggalkan jendela aplikasi examManta saat ujian berlangsung."
                    )
                    if (activity != null && !showExitPinDialog) {
                        LockdownController.reassertExamForeground(activity)
                    }
                }
                Lifecycle.Event.ON_RESUME -> {
                    webViewRef?.onResume()
                    if (activity != null) {
                        LockdownController.enableLockdown(activity)
                        if (activity.isInMultiWindowMode) {
                            onRecordViolation(
                                ViolationType.MULTI_WINDOW_DETECTED,
                                "Perangkat terdeteksi dalam mode Split-Screen / Multi-Window."
                            )
                        }
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.apply {
                stopLoading()
                destroy()
            }
        }
    }

    // Periodic security network integrity check during exam
    LaunchedEffect(selectedMode) {
        while (true) {
            delay(15_000L)
            onPeriodicNetworkCheck()
        }
    }

    // Block hardware/gesture Back navigation and log attempt silently
    BackHandler(enabled = !isAuthorizedExiting && !showExitPinDialog) {
        onRecordViolation(
            ViolationType.BACK_NAVIGATION_ATTEMPT,
            "Siswa mencoba menekan tombol Back untuk keluar dari halaman ujian."
        )
        if (activity != null) {
            LockdownController.rehideSystemBars(activity)
        }
    }

    if (showExitPinDialog) {
        PinAuthorizationDialog(
            title = "Akhiri Sesi Lockdown",
            subtitle = "Hanya Pengawas Ujian yang dapat mengeluarkan siswa dari sesi ujian. Masukkan password pengawas.",
            confirmLabel = "Keluarkan Siswa",
            fieldLabel = "Password Pengawas",
            placeholderText = "Masukkan password pengawas",
            helperText = "Password pengawas khusus untuk mengeluarkan siswa dari aplikasi.",
            errorText = "Password pengawas salah. Hubungi pengawas ujian.",
            onVerifyPin = onVerifyProctorPassword,
            onSuccess = {
                isAuthorizedExiting = true
                showExitPinDialog = false
                if (activity != null) {
                    LockdownController.disableLockdown(activity)
                }
                onAuthorizedExit()
            },
            onDismiss = { showExitPinDialog = false },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        // Hardened Responsive Exam Security Header Bar (No Moodle URL displayed anywhere)
        Surface(
            color = Color(0xFF072F22),
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isWideScreen = maxWidth >= 600.dp

                Column(modifier = Modifier.fillMaxWidth()) {
                    if (isWideScreen) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = "Lockdown Aktif",
                                    tint = Color(0xFF5BD3A5),
                                    modifier = Modifier.size(18.dp),
                                )
                                Column {
                                    Text(
                                        text = "${student.name} (${student.className})",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "NIS ${student.nis} • ${selectedMode.shortLabel} • Server Tersembunyi",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.78f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                StatusPill(
                                    text = "Pelanggaran: $sessionViolationCount",
                                    icon = Icons.Rounded.Shield,
                                    containerColor = if (sessionViolationCount > 0) AlertRed else Color.White.copy(alpha = 0.14f),
                                    contentColor = Color.White,
                                    modifier = Modifier.testTag("violation_counter_pill"),
                                )
                                if (simulation.enabled) {
                                    SimulationCheatMenuButton(
                                        expanded = showSimCheatMenu,
                                        onExpandChange = { showSimCheatMenu = it },
                                        onRecordViolation = onRecordViolation,
                                    )
                                }
                                IconButton(
                                    onClick = { webViewRef?.reload() },
                                    modifier = Modifier.testTag("reload_moodle_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "Muat Ulang Moodle",
                                        tint = Color.White,
                                    )
                                }
                                ProctorExitPillButton(onClick = { showExitPinDialog = true })
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            // Row 1: Student identity on left, Refresh + Pengawas on right (never wraps vertically)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = "Lockdown Aktif",
                                        tint = Color(0xFF5BD3A5),
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = "${student.name} (${student.className})",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    IconButton(
                                        onClick = { webViewRef?.reload() },
                                        modifier = Modifier
                                            .size(40.dp)
                                            .minimumInteractiveComponentSize()
                                            .testTag("reload_moodle_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = "Muat Ulang Moodle",
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                    ProctorExitPillButton(onClick = { showExitPinDialog = true })
                                }
                            }

                            // Row 2: NIS + Mode on left, Violation counter + optional Simulation button on right
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "NIS ${student.nis} • ${selectedMode.shortLabel} • Aman",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.78f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    if (simulation.enabled) {
                                        SimulationCheatMenuButton(
                                            expanded = showSimCheatMenu,
                                            onExpandChange = { showSimCheatMenu = it },
                                            onRecordViolation = onRecordViolation,
                                        )
                                    }
                                    StatusPill(
                                        text = "Pelanggaran: $sessionViolationCount",
                                        icon = Icons.Rounded.Shield,
                                        containerColor = if (sessionViolationCount > 0) AlertRed else Color.White.copy(alpha = 0.14f),
                                        contentColor = Color.White,
                                        modifier = Modifier.testTag("violation_counter_pill"),
                                    )
                                }
                            }
                        }
                    }

                    if (loadProgress in 1..99) {
                        LinearProgressIndicator(
                            progress = { loadProgress / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp),
                            color = Color(0xFFF2C95C),
                        )
                    }
                }
            }
        }

        // Live Violation Alert Banner
        AnimatedVisibility(visible = latestViolationAlert != null) {
            Surface(
                color = examColors.alertContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, examColors.alert)
                    .testTag("violation_alert_banner"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = examColors.alert,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "PELANGGARAN TERCATAT OTOMATIS",
                            style = MaterialTheme.typography.labelSmall,
                            color = examColors.alert,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = latestViolationAlert.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = examColors.onAlertContainer,
                        )
                    }
                    IconButton(onClick = onDismissViolationAlert) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Tutup Peringatan",
                            tint = examColors.alert,
                        )
                    }
                }
            }
        }

        // Hardened Moodle Exam WebView Area (Address Bar & URL completely hidden)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                        webViewRef = this
                        isHapticFeedbackEnabled = false
                        isLongClickable = false
                        setOnLongClickListener { true } // Prevent link URL peek / copy menu

                        // Enable Moodle session & SSO cookies cleanly
                        val cookieManager = CookieManager.getInstance()
                        cookieManager.setAcceptCookie(true)
                        cookieManager.setAcceptThirdPartyCookies(this, true)

                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            databaseEnabled = true
                            useWideViewPort = true
                            loadWithOverviewMode = true
                            loadsImagesAutomatically = true
                            builtInZoomControls = true
                            displayZoomControls = false
                            mediaPlaybackRequiresUserGesture = false
                            javaScriptCanOpenWindowsAutomatically = true
                            setSupportMultipleWindows(true)
                            allowFileAccess = false
                            allowContentAccess = false
                            cacheMode = WebSettings.LOAD_DEFAULT
                            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                            // Remove "; wv" token so Moodle themes & login pages treat it as standard mobile browser
                            userAgentString = userAgentString.replace("; wv", "")
                        }

                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                loadProgress = newProgress
                            }

                            override fun onCreateWindow(
                                view: WebView?,
                                isDialog: Boolean,
                                isUserGesture: Boolean,
                                resultMsg: Message?,
                            ): Boolean {
                                // Keep Moodle popup / quiz attempt links inside this locked WebView
                                val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                                val tempWebView = WebView(ctx).apply {
                                    webViewClient = object : WebViewClient() {
                                        override fun shouldOverrideUrlLoading(
                                            popupView: WebView?,
                                            request: WebResourceRequest?,
                                        ): Boolean {
                                            val popupUri = request?.url ?: return true
                                            if (isMoodleUrlAllowed(popupUri, allowedHost)) {
                                                view?.loadUrl(popupUri.toString())
                                            } else {
                                                onRecordViolation(
                                                    ViolationType.FORBIDDEN_URL_NAVIGATION,
                                                    "Percobaan membuka tautan eksternal di luar server Moodle diblokir."
                                                )
                                            }
                                            return true
                                        }
                                    }
                                }
                                transport.webView = tempWebView
                                resultMsg.sendToTarget()
                                return true
                            }
                        }

                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?,
                            ): Boolean {
                                val targetUri = request?.url ?: return true
                                return if (isMoodleUrlAllowed(targetUri, allowedHost)) {
                                    false
                                } else {
                                    onRecordViolation(
                                        ViolationType.FORBIDDEN_URL_NAVIGATION,
                                        "Percobaan membuka tautan eksternal (${targetUri.host ?: "eksternal"}) diblokir."
                                    )
                                    true
                                }
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                CookieManager.getInstance().flush()
                                // Hide long-press URL callouts without breaking Moodle forms/quizzes
                                view?.evaluateJavascript(
                                    """
                                    (function() {
                                      var style = document.createElement('style');
                                      style.innerHTML = 'a, img { -webkit-touch-callout: none !important; }';
                                      if (document.head) document.head.appendChild(style);
                                    })();
                                    """.trimIndent(),
                                    null
                                )
                            }

                            override fun onReceivedError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                error: WebResourceError?,
                            ) {
                                if (request?.isForMainFrame == true && !simulation.enabled) {
                                    webLoadError = "Halaman ujian belum merespons. Periksa koneksi Wi-Fi atau internet perangkat."
                                }
                            }
                        }

                        if (simulation.enabled && simulation.renderSimulatedMoodlePortal) {
                            val html = buildSimulatedMoodleHtml(
                                schoolName = schoolConfig.schoolName,
                                student = student,
                                mode = selectedMode,
                                isDarkTheme = isDarkTheme,
                            )
                            loadDataWithBaseURL(targetMoodleUrl, html, "text/html", "UTF-8", null)
                        } else {
                            webLoadError = null
                            loadUrl(targetMoodleUrl)
                        }
                    }
                },
                update = { view ->
                    webViewRef = view
                },
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("moodle_webview"),
            )

            // Fallback overlay if real Moodle server is unreachable (URL stays strictly hidden)
            if (webLoadError != null && !simulation.enabled) {
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = examColors.alert,
                            modifier = Modifier.size(48.dp),
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Server Moodle Belum Merespons",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Server ujian ${GradeLevel.fromString(student.gradeLevel).label} belum dapat dijangkau. Pastikan jaringan ujian aktif lalu muat ulang.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Row(
                            modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = {
                                    webLoadError = null
                                    webViewRef?.loadUrl(targetMoodleUrl)
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Muat Ulang", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = { showExitPinDialog = true },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = examColors.alert),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("Pengawas", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProctorExitPillButton(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = AlertRed.copy(alpha = 0.92f),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("proctor_exit_button"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ExitToApp,
                contentDescription = "Keluar Pengawas",
                tint = Color.White,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = "Pengawas",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun SimulationCheatMenuButton(
    expanded: Boolean,
    onExpandChange: (Boolean) -> Unit,
    onRecordViolation: (ViolationType, String) -> Unit,
) {
    Box {
        IconButton(
            onClick = { onExpandChange(true) },
            modifier = Modifier
                .size(36.dp)
                .minimumInteractiveComponentSize()
                .testTag("sim_cheat_menu_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.BugReport,
                contentDescription = "Simulasi Uji Pelanggaran",
                tint = Color(0xFFF2C95C),
                modifier = Modifier.size(18.dp),
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandChange(false) },
        ) {
            DropdownMenuItem(
                text = { Text("Simulasi: Pindah Aplikasi / Home") },
                onClick = {
                    onExpandChange(false)
                    onRecordViolation(
                        ViolationType.APP_SWITCH_ATTEMPT,
                        "[Simulasi] Terdeteksi upaya menekan tombol Home / Recent Apps."
                    )
                },
            )
            DropdownMenuItem(
                text = { Text("Simulasi: Deteksi Split-Screen") },
                onClick = {
                    onExpandChange(false)
                    onRecordViolation(
                        ViolationType.MULTI_WINDOW_DETECTED,
                        "[Simulasi] Layar terbagi (Split-Screen) diaktifkan."
                    )
                },
            )
            DropdownMenuItem(
                text = { Text("Simulasi: Upaya Screenshot") },
                onClick = {
                    onExpandChange(false)
                    onRecordViolation(
                        ViolationType.SCREENSHOT_OR_CAPTURE_BLOCKED,
                        "[Simulasi] FLAG_SECURE memblokir percobaan tangkapan layar."
                    )
                },
            )
            DropdownMenuItem(
                text = { Text("Simulasi: Paket Data Aktif di LAN") },
                onClick = {
                    onExpandChange(false)
                    onRecordViolation(
                        ViolationType.NETWORK_TAMPERING,
                        "[Simulasi] Paket data seluler diaktifkan saat ujian lokal berlangsung."
                    )
                },
            )
        }
    }
}

private fun isMoodleUrlAllowed(uri: Uri, allowedHost: String): Boolean {
    val scheme = uri.scheme?.lowercase().orEmpty()
    if (scheme in setOf("about", "data", "blob", "javascript")) return true
    if (scheme != "http" && scheme != "https") return false
    if (allowedHost.isBlank()) return true
    val targetHost = uri.host.orEmpty()
    return targetHost.equals(allowedHost, ignoreCase = true) ||
        targetHost.endsWith(".$allowedHost", ignoreCase = true)
}

private fun buildSimulatedMoodleHtml(
    schoolName: String,
    student: StudentEntity,
    mode: ExamMode,
    isDarkTheme: Boolean,
): String {
    val gradeLabel = GradeLevel.fromString(student.gradeLevel).label
    val pageBg = if (isDarkTheme) "#0e1512" else "#f3f6f4"
    val textColor = if (isDarkTheme) "#e4ece7" else "#13201b"
    val cardBg = if (isDarkTheme) "#151f1b" else "#ffffff"
    val metaColor = if (isDarkTheme) "#aebeb6" else "#4b5d56"
    val borderColor = if (isDarkTheme) "#37473f" else "#d7e0dc"
    val headingAccent = if (isDarkTheme) "#5bd3a5" else "#0b4f3a"
    val dangerBg = if (isDarkTheme) "#4d1412" else "#fdecec"
    val dangerText = if (isDarkTheme) "#ffdad6" else "#b3261e"
    val dangerBorder = if (isDarkTheme) "#8c2d29" else "#f5c2c0"
    val statusColor = if (isDarkTheme) "#5bd3a5" else "#146c43"
    return """
        <!DOCTYPE html>
        <html lang="id">
        <head>
            <meta charset="UTF-8" />
            <meta name="viewport" content="width=device-width, initial-scale=1.0, user-scalable=no" />
            <style>
                body {
                    font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
                    background: $pageBg;
                    color: $textColor;
                    margin: 0;
                    padding: 16px;
                    -webkit-user-select: none;
                    user-select: none;
                    -webkit-touch-callout: none;
                }
                .banner {
                    background: linear-gradient(135deg, #0b4f3a, #116b4f);
                    color: #fff;
                    padding: 16px;
                    border-radius: 14px;
                    margin-bottom: 16px;
                }
                .badge {
                    display: inline-block;
                    background: rgba(242, 201, 92, 0.25);
                    color: #f9dc88;
                    font-size: 11px;
                    font-weight: 700;
                    padding: 4px 10px;
                    border-radius: 99px;
                    margin-bottom: 6px;
                }
                .card {
                    background: $cardBg;
                    border: 1px solid $borderColor;
                    border-radius: 14px;
                    padding: 16px;
                    box-shadow: 0 2px 10px rgba(0,0,0,0.05);
                    margin-bottom: 14px;
                }
                .meta {
                    font-size: 12px;
                    color: $metaColor;
                    margin-top: 4px;
                }
                .option {
                    display: flex;
                    align-items: center;
                    gap: 10px;
                    padding: 12px;
                    border: 1px solid $borderColor;
                    border-radius: 10px;
                    margin-top: 8px;
                    cursor: pointer;
                }
                .btn {
                    background: #0b4f3a;
                    color: #fff;
                    border: none;
                    padding: 12px 18px;
                    border-radius: 10px;
                    font-weight: 600;
                    width: 100%;
                    margin-top: 12px;
                    font-size: 14px;
                }
                .btn-danger {
                    background: $dangerBg;
                    color: $dangerText;
                    border: 1px solid $dangerBorder;
                    margin-top: 8px;
                }
                #status {
                    margin-top: 10px;
                    font-size: 13px;
                    font-weight: 600;
                    color: $statusColor;
                }
            </style>
        </head>
        <body>
            <div class="banner">
                <div class="badge">SIMULASI PORTAL MOODLE CBT • ${mode.shortLabel}</div>
                <h2 style="margin:0;font-size:18px;">$schoolName</h2>
                <div style="font-size:12px;opacity:.9;margin-top:4px;">
                    Server Moodle $gradeLabel • Alamat Server Tersembunyi &amp; Terlindungi
                </div>
            </div>

            <div class="card">
                <strong>Peserta Ujian:</strong> ${student.name} (NIS: ${student.nis})
                <div class="meta">Kelas: ${student.className} • ${student.gender} • ${student.seatNumber.ifBlank { "Ruang CBT" }}</div>
            </div>

            <div class="card">
                <div style="font-size:12px;color:$headingAccent;font-weight:700;">SOAL NO. 1 / 40 • PENILAIAN AKHIR SEMESTER</div>
                <p style="font-size:15px;line-height:1.5;">
                    Manakah protokol jaringan yang digunakan pada server lokal Moodle sekolah agar perangkat siswa dapat mengakses soal ujian melalui Wi-Fi tanpa paket data internet?
                </p>
                <label class="option"><input type="radio" name="q1" value="A" /> A. Local Area Network (LAN) Intranet</label>
                <label class="option"><input type="radio" name="q1" value="B" /> B. Jaringan Seluler 4G Publik</label>
                <label class="option"><input type="radio" name="q1" value="C" /> C. Bluetooth Tethering</label>
                <button class="btn" onclick="document.getElementById('status').innerText='Jawaban tersimpan ke sesi Moodle CBT!';">
                    Simpan Jawaban
                </button>
                <a href="https://www.google.com" style="text-decoration:none;">
                    <button type="button" class="btn btn-danger">
                        Uji Blokir Tautan Luar (Buka google.com)
                    </button>
                </a>
                <div id="status"></div>
            </div>
        </body>
        </html>
    """.trimIndent()
}
