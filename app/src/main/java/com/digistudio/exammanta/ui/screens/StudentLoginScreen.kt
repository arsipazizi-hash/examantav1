package com.digistudio.exammanta.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Class
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Wc
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.digistudio.exammanta.R
import com.digistudio.exammanta.data.local.StudentEntity
import com.digistudio.exammanta.data.model.ExamMode
import com.digistudio.exammanta.data.model.GradeLevel
import com.digistudio.exammanta.data.model.SchoolConfig
import com.digistudio.exammanta.data.repository.SyncOutcome
import com.digistudio.exammanta.ui.components.PinAuthorizationDialog
import com.digistudio.exammanta.ui.components.SchoolLogoAvatar
import com.digistudio.exammanta.ui.components.StatusPill
import com.digistudio.exammanta.ui.theme.LocalExamColors

@Composable
fun StudentLoginScreen(
    schoolConfig: SchoolConfig,
    students: List<StudentEntity>,
    nisInput: String,
    verifiedStudent: StudentEntity?,
    selectedMode: ExamMode,
    isSyncing: Boolean,
    syncOutcome: SyncOutcome?,
    isDarkTheme: Boolean,
    onToggleTheme: (Boolean) -> Unit,
    onNisChange: (String) -> Unit,
    onSelectMode: (ExamMode) -> Unit,
    onProceedToConnectivity: () -> Unit,
    onSyncNow: () -> Unit,
    onAutoSyncResume: () -> Unit,
    onVerifyAdminPassword: (String) -> Boolean,
    onOpenAdminDashboard: () -> Unit,
) {
    val examColors = LocalExamColors.current
    val focusManager = LocalFocusManager.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var showAdminAuthDialog by remember { mutableStateOf(false) }

    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onAutoSyncResume()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    if (showAdminAuthDialog) {
        PinAuthorizationDialog(
            title = "Otorisasi Admin",
            subtitle = "Masukkan password admin untuk mengelola identitas sekolah, database siswa, dan pengaturan ujian.",
            confirmLabel = "Masuk Admin",
            fieldLabel = "Password Admin",
            placeholderText = "Masukkan password admin",
            helperText = "Hanya Admin yang dapat mengubah pengaturan aplikasi.",
            errorText = "Password admin salah. Akses ditolak.",
            onVerifyPin = onVerifyAdminPassword,
            onSuccess = {
                showAdminAuthDialog = false
                onOpenAdminDashboard()
            },
            onDismiss = { showAdminAuthDialog = false },
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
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
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Full-bleed Dynamic Institutional Header Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 224.dp)
                        .height(IntrinsicSize.Min),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_exam_banner),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize(),
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = if (isDarkTheme) {
                                        listOf(
                                            Color(0xE6031711),
                                            Color(0xF5072C20),
                                        )
                                    } else {
                                        listOf(
                                            Color(0xD9052B1F),
                                            Color(0xEB0B4F3A),
                                        )
                                    }
                                )
                            )
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            StatusPill(
                                text = "examManta v${schoolConfig.configVersion}",
                                icon = Icons.Rounded.Security,
                                containerColor = Color.White.copy(alpha = 0.16f),
                                contentColor = Color.White,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Surface(
                                    onClick = { onToggleTheme(!isDarkTheme) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color.White.copy(alpha = 0.16f),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("theme_toggle_button"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                            contentDescription = if (isDarkTheme) "Ubah ke tema terang" else "Ubah ke tema gelap",
                                            tint = Color(0xFFF2C95C),
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = if (isDarkTheme) "Terang" else "Gelap",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Color.White,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }

                                Surface(
                                    onClick = { showAdminAuthDialog = true },
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color.White.copy(alpha = 0.14f),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("open_admin_button"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AdminPanelSettings,
                                            contentDescription = "Panel Admin",
                                            tint = Color(0xFFF2C95C),
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = "Admin",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Color.White,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 24.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            SchoolLogoAvatar(
                                logoUri = schoolConfig.logoUri,
                                schoolName = schoolConfig.schoolName,
                                size = 70.dp,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "PORTAL UJIAN RESMI",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFF2C95C),
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = schoolConfig.schoolName,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Exam Lockdown Browser • Moodle CBT",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.8f),
                                )
                            }
                        }
                    }
                }

                // Main Content Container overlapping banner cleanly
                Column(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .offset(y = (-22).dp)
                        .padding(horizontal = 16.dp)
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Card 1: Identifikasi Peserta Ujian
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(18.dp),
                            ),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Identifikasi Peserta Ujian",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Masukkan NIS Anda. Nama, kelas, dan jenis kelamin terisi otomatis dan terkunci.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            OutlinedTextField(
                                value = nisInput,
                                onValueChange = onNisChange,
                                shape = RoundedCornerShape(12.dp),
                                label = { Text("Nomor Induk Siswa (NIS)") },
                                placeholder = { Text("Ketik NIS peserta ujian") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Badge,
                                        contentDescription = null,
                                    )
                                },
                                trailingIcon = {
                                    if (nisInput.isNotEmpty()) {
                                        IconButton(onClick = { onNisChange("") }) {
                                            Icon(
                                                imageVector = Icons.Rounded.Clear,
                                                contentDescription = "Hapus NIS",
                                            )
                                        }
                                    }
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Done,
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = { focusManager.clearFocus() }
                                ),
                                isError = nisInput.trim().length >= 4 && verifiedStudent == null,
                                supportingText = {
                                    when {
                                        verifiedStudent != null -> {
                                            Text(
                                                "NIS cocok • Data peserta terverifikasi.",
                                                color = examColors.verified,
                                            )
                                        }
                                        nisInput.trim().length >= 4 -> {
                                            Text(
                                                "NIS belum ditemukan dalam database sekolah.",
                                                color = MaterialTheme.colorScheme.error,
                                            )
                                        }
                                        else -> {
                                            Text("${students.size} data siswa tersinkron di perangkat.")
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("nis_input"),
                            )

                            // Neat Locked Read-Only Fields: Nama, Kelas, Jenis Kelamin
                            LockedStudentTextField(
                                value = verifiedStudent?.name.orEmpty(),
                                label = "Nama Lengkap",
                                placeholder = "Otomatis terisi",
                                leadingIcon = Icons.Rounded.Person,
                                isVerified = verifiedStudent != null,
                                tag = "readonly_student_name",
                            )

                            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                if (maxWidth < 310.dp) {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        LockedStudentTextField(
                                            value = verifiedStudent?.className.orEmpty(),
                                            label = "Kelas",
                                            placeholder = "Otomatis",
                                            leadingIcon = Icons.Rounded.Class,
                                            isVerified = verifiedStudent != null,
                                            tag = "readonly_student_class",
                                        )
                                        LockedStudentTextField(
                                            value = verifiedStudent?.gender.orEmpty(),
                                            label = "Jenis Kelamin",
                                            placeholder = "Otomatis",
                                            leadingIcon = Icons.Rounded.Wc,
                                            isVerified = verifiedStudent != null,
                                            tag = "readonly_student_gender",
                                        )
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        LockedStudentTextField(
                                            value = verifiedStudent?.className.orEmpty(),
                                            label = "Kelas",
                                            placeholder = "Otomatis",
                                            leadingIcon = Icons.Rounded.Class,
                                            isVerified = verifiedStudent != null,
                                            tag = "readonly_student_class",
                                            modifier = Modifier.weight(1f),
                                        )

                                        LockedStudentTextField(
                                            value = verifiedStudent?.gender.orEmpty(),
                                            label = "Jenis Kelamin",
                                            placeholder = "Otomatis",
                                            leadingIcon = Icons.Rounded.Wc,
                                            isVerified = verifiedStudent != null,
                                            tag = "readonly_student_gender",
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }

                            AnimatedVisibility(
                                visible = verifiedStudent != null,
                                enter = fadeIn() + expandVertically(),
                                exit = fadeOut() + shrinkVertically(),
                            ) {
                                verifiedStudent?.let { student ->
                                    val grade = GradeLevel.fromString(student.gradeLevel)
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = examColors.verifiedContainer,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(
                                                width = 1.dp,
                                                color = examColors.verified.copy(alpha = 0.35f),
                                                shape = RoundedCornerShape(12.dp),
                                            )
                                            .testTag("verified_student_card"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = examColors.verified,
                                            )
                                            Column {
                                                Text(
                                                    text = "TERVERIFIKASI • RUTE MOODLE ${grade.label.uppercase()}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = examColors.onVerifiedContainer,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                                Text(
                                                    text = buildString {
                                                        append("Alamat server ujian disematkan secara tersembunyi.")
                                                        if (student.seatNumber.isNotBlank()) {
                                                            append(" (${student.seatNumber})")
                                                        }
                                                    },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = examColors.onVerifiedContainer,
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (nisInput.trim().isNotEmpty() && verifiedStudent == null && nisInput.trim().length >= 4) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ErrorOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                        )
                                        Text(
                                            text = "NIS \"${nisInput.trim()}\" tidak terdaftar. Hubungi pengawas ruang.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Card 2: Mode Pelaksanaan Ujian & Tombol Masuk
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(18.dp),
                            ),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = "Mode Pelaksanaan Ujian",
                                style = MaterialTheme.typography.titleMedium,
                            )

                            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                if (maxWidth < 300.dp) {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        ExamModeOptionCard(
                                            mode = ExamMode.OFFLINE_LAN,
                                            selected = selectedMode == ExamMode.OFFLINE_LAN,
                                            icon = Icons.Rounded.Router,
                                            title = "OFFLINE (LAN)",
                                            subtitle = "Wi-Fi Server Lokal\nPaket Data Mati",
                                            onClick = { onSelectMode(ExamMode.OFFLINE_LAN) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("mode_offline_card"),
                                        )
                                        ExamModeOptionCard(
                                            mode = ExamMode.ONLINE_INTERNET,
                                            selected = selectedMode == ExamMode.ONLINE_INTERNET,
                                            icon = Icons.Rounded.Cloud,
                                            title = "ONLINE (Web)",
                                            subtitle = "Internet Aktif\nWi-Fi / Paket Data",
                                            onClick = { onSelectMode(ExamMode.ONLINE_INTERNET) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("mode_online_card"),
                                        )
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(IntrinsicSize.Max),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        ExamModeOptionCard(
                                            mode = ExamMode.OFFLINE_LAN,
                                            selected = selectedMode == ExamMode.OFFLINE_LAN,
                                            icon = Icons.Rounded.Router,
                                            title = "OFFLINE (LAN)",
                                            subtitle = "Wi-Fi Server Lokal\nPaket Data Mati",
                                            onClick = { onSelectMode(ExamMode.OFFLINE_LAN) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .testTag("mode_offline_card"),
                                        )
                                        ExamModeOptionCard(
                                            mode = ExamMode.ONLINE_INTERNET,
                                            selected = selectedMode == ExamMode.ONLINE_INTERNET,
                                            icon = Icons.Rounded.Cloud,
                                            title = "ONLINE (Web)",
                                            subtitle = "Internet Aktif\nWi-Fi / Paket Data",
                                            onClick = { onSelectMode(ExamMode.ONLINE_INTERNET) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .testTag("mode_online_card"),
                                        )
                                    }
                                }
                            }

                            Button(
                                onClick = onProceedToConnectivity,
                                enabled = verifiedStudent != null,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(vertical = 15.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_submit_button"),
                            ) {
                                Text(
                                    text = if (verifiedStudent != null) {
                                        "Masuk ke Ujian ${GradeLevel.fromString(verifiedStudent.gradeLevel).label}"
                                    } else {
                                        "Masukkan NIS Terdaftar Dahulu"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                )
                            }
                        }
                    }

                    // Card 3: Sinkronisasi Terpusat (Rapi & Sejajar)
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(18.dp),
                            ),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Dns,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Column {
                                        Text(
                                            text = "Pembaruan Data Sekolah",
                                            style = MaterialTheme.typography.titleSmall,
                                        )
                                        Text(
                                            text = "Sinkronisasi otomatis saat membuka aplikasi",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                OutlinedButton(
                                    onClick = onSyncNow,
                                    enabled = !isSyncing,
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier.testTag("login_sync_button"),
                                ) {
                                    if (isSyncing) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.Sync,
                                            contentDescription = "Sinkronkan",
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Sinkron", maxLines = 1, softWrap = false)
                                }
                            }
                            syncOutcome?.let { outcome ->
                                Text(
                                    text = outcome.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (outcome.success) examColors.verified else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun LockedStudentTextField(
    value: String,
    label: String,
    placeholder: String,
    leadingIcon: ImageVector,
    isVerified: Boolean,
    tag: String,
    modifier: Modifier = Modifier,
) {
    val examColors = LocalExamColors.current
    val activeBg = if (isVerified) {
        examColors.verifiedContainer.copy(alpha = 0.42f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    }
    OutlinedTextField(
        value = value,
        onValueChange = {},
        readOnly = true,
        enabled = false,
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        label = {
            Text(
                text = label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        placeholder = {
            Text(
                text = placeholder,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        leadingIcon = {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
        },
        trailingIcon = {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = "Terkunci tidak dapat diedit",
                modifier = Modifier.size(15.dp),
            )
        },
        colors = OutlinedTextFieldDefaults.colors(
            disabledTextColor = MaterialTheme.colorScheme.onSurface,
            disabledContainerColor = activeBg,
            disabledBorderColor = if (isVerified) examColors.verified.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline,
            disabledLabelColor = if (isVerified) examColors.verified else MaterialTheme.colorScheme.onSurfaceVariant,
            disabledLeadingIconColor = if (isVerified) examColors.verified else MaterialTheme.colorScheme.onSurfaceVariant,
            disabledTrailingIconColor = if (isVerified) examColors.verified else MaterialTheme.colorScheme.onSurfaceVariant,
            disabledPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag(tag),
    )
}

@Composable
private fun ExamModeOptionCard(
    mode: ExamMode,
    selected: Boolean,
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.surface
    }

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .border(if (selected) 2.dp else 1.dp, borderColor, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize(),
        color = containerColor,
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = mode.label,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
