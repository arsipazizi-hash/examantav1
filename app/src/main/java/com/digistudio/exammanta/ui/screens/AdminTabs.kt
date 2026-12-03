package com.digistudio.exammanta.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.digistudio.exammanta.data.local.CheatLogEntity
import com.digistudio.exammanta.data.local.StudentEntity
import com.digistudio.exammanta.data.model.SchoolConfig
import com.digistudio.exammanta.data.repository.SyncOutcome
import com.digistudio.exammanta.ui.components.SchoolLogoAvatar
import com.digistudio.exammanta.ui.theme.LocalExamColors
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun IdentityAndUrlsTab(
    config: SchoolConfig,
    onSaveConfig: (SchoolConfig) -> Unit,
) {
    val context = LocalContext.current
    var schoolName by remember(config) { mutableStateOf(config.schoolName) }
    var logoUri by remember(config) { mutableStateOf(config.logoUri) }
    var adminPassword by remember(config) { mutableStateOf(config.adminPassword) }
    var proctorPassword by remember(config) { mutableStateOf(config.proctorPassword) }
    var offlineX by remember(config) { mutableStateOf(config.offlineUrlX) }
    var offlineXI by remember(config) { mutableStateOf(config.offlineUrlXI) }
    var offlineXII by remember(config) { mutableStateOf(config.offlineUrlXII) }
    var onlineX by remember(config) { mutableStateOf(config.onlineUrlX) }
    var onlineXI by remember(config) { mutableStateOf(config.onlineUrlXI) }
    var onlineXII by remember(config) { mutableStateOf(config.onlineUrlXII) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { selectedUri: Uri? ->
        if (selectedUri != null) {
            val savedPath = copyLogoToInternalStorage(context, selectedUri)
            if (savedPath != null) {
                logoUri = savedPath
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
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
                Text("Identitas Sekolah & Keamanan", style = MaterialTheme.typography.titleMedium)

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    SchoolLogoAvatar(
                        logoUri = logoUri,
                        schoolName = schoolName,
                        size = 68.dp,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.testTag("pick_school_logo_button"),
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Ganti Logo Sekolah")
                        }
                        if (logoUri != null) {
                            TextButton(
                                onClick = { logoUri = null },
                                modifier = Modifier.testTag("reset_school_logo_button"),
                            ) {
                                Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Kembalikan Logo Default")
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = schoolName,
                    onValueChange = { schoolName = it },
                    label = { Text("Nama Sekolah") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_school_name_input"),
                )

                OutlinedTextField(
                    value = adminPassword,
                    onValueChange = { adminPassword = it },
                    label = { Text("Password Admin Biasa (Edit Pengaturan)") },
                    supportingText = { Text("Dapat digunakan untuk membuka Panel Admin.") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_new_password_input"),
                )

                OutlinedTextField(
                    value = proctorPassword,
                    onValueChange = { proctorPassword = it },
                    label = { Text("Password Pengawas (Keluar Sesi Ujian)") },
                    supportingText = { Text("Khusus pengawas untuk mengeluarkan siswa dari mode lockdown.") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("proctor_new_password_input"),
                )
            }
        }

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
                Text("Pemetaan Endpoint Moodle Per Jenjang", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Siswa otomatis diarahkan ke URL Moodle sesuai kelas & mode ujian.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Text("Mode OFFLINE (Server Lokal LAN)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                OutlinedTextField(value = offlineX, onValueChange = { offlineX = it }, label = { Text("Moodle LAN Kelas X") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = offlineXI, onValueChange = { offlineXI = it }, label = { Text("Moodle LAN Kelas XI") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = offlineXII, onValueChange = { offlineXII = it }, label = { Text("Moodle LAN Kelas XII") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                Text("Mode ONLINE (Internet)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                OutlinedTextField(value = onlineX, onValueChange = { onlineX = it }, label = { Text("Moodle Online Kelas X") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = onlineXI, onValueChange = { onlineXI = it }, label = { Text("Moodle Online Kelas XI") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = onlineXII, onValueChange = { onlineXII = it }, label = { Text("Moodle Online Kelas XII") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                Button(
                    onClick = {
                        onSaveConfig(
                            config.copy(
                                schoolName = schoolName.ifBlank { "MAN KOTA MOJOKERTO" },
                                logoUri = logoUri,
                                adminPassword = adminPassword.ifBlank { "admin123" },
                                proctorPassword = proctorPassword.ifBlank { "123456" },
                                offlineUrlX = offlineX,
                                offlineUrlXI = offlineXI,
                                offlineUrlXII = offlineXII,
                                onlineUrlX = onlineX,
                                onlineUrlXI = onlineXI,
                                onlineUrlXII = onlineXII,
                            )
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_save_config_button"),
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Simpan Perubahan Konfigurasi")
                }
            }
        }
    }
}

@Composable
fun StudentsManagementTab(
    students: List<StudentEntity>,
    onUpsertStudent: (StudentEntity) -> Unit,
    onDeleteStudent: (String) -> Unit,
    onImportCsv: (String) -> Unit,
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var gradeFilter by remember { mutableStateOf("ALL") }
    var editingStudent by remember { mutableStateOf<StudentEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showCsvImportDialog by remember { mutableStateOf(false) }

    val directFilePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val content = readTextFromDocumentUri(context, uri)
            if (!content.isNullOrBlank()) {
                onImportCsv(content)
            }
        }
    }

    val filtered = remember(students, searchQuery, gradeFilter) {
        students.filter { s ->
            val matchesGrade = gradeFilter == "ALL" || s.gradeLevel.equals(gradeFilter, ignoreCase = true)
            val matchesSearch = searchQuery.isBlank() ||
                s.nis.contains(searchQuery, ignoreCase = true) ||
                s.name.contains(searchQuery, ignoreCase = true) ||
                s.className.contains(searchQuery, ignoreCase = true)
            matchesGrade && matchesSearch
        }
    }

    if (showAddDialog || editingStudent != null) {
        StudentEditorDialog(
            initial = editingStudent,
            onSave = { student ->
                onUpsertStudent(student)
                showAddDialog = false
                editingStudent = null
            },
            onDismiss = {
                showAddDialog = false
                editingStudent = null
            },
        )
    }

    if (showCsvImportDialog) {
        CsvImportDialog(
            onImport = { csv ->
                onImportCsv(csv)
                showCsvImportDialog = false
            },
            onDismiss = { showCsvImportDialog = false },
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            if (maxWidth >= 500.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { showAddDialog = true },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("add_student_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Tambah", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                    Button(
                        onClick = {
                            directFilePickerLauncher.launch(
                                arrayOf("text/*", "text/csv", "text/comma-separated-values", "application/json", "*/*")
                            )
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("upload_student_file_button"),
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Upload File", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = { showCsvImportDialog = true },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("import_csv_button"),
                    ) {
                        Text("Tempel / Template", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = { showAddDialog = true },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("add_student_button"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Tambah", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                        Button(
                            onClick = {
                                directFilePickerLauncher.launch(
                                    arrayOf("text/*", "text/csv", "text/comma-separated-values", "application/json", "*/*")
                                )
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("upload_student_file_button"),
                        ) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Upload File", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    OutlinedButton(
                        onClick = { showCsvImportDialog = true },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("import_csv_button"),
                    ) {
                        Text("Tempel / Template CSV", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = { Text("Cari NIS, Nama, atau Kelas") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("ALL" to "Semua (${students.size})", "X" to "Kelas X", "XI" to "Kelas XI", "XII" to "Kelas XII").forEach { (code, label) ->
                FilterChip(
                    selected = gradeFilter == code,
                    onClick = { gradeFilter = code },
                    label = { Text(label, maxLines = 1, softWrap = false) },
                )
            }
        }

        if (filtered.isEmpty()) {
            Card(shape = RoundedCornerShape(16.dp)) {
                Text(
                    text = "Belum ada data siswa yang cocok.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(20.dp),
                )
            }
        } else {
            filtered.forEach { student ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = student.name,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "NIS ${student.nis} • ${student.className} (${student.gender}) • Jenjang ${student.gradeLevel}" +
                                    if (student.seatNumber.isNotBlank()) " • ${student.seatNumber}" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        val examColors = LocalExamColors.current
                        Row {
                            IconButton(onClick = { editingStudent = student }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit Siswa")
                            }
                            IconButton(onClick = { onDeleteStudent(student.nis) }) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = "Hapus Siswa",
                                    tint = examColors.alert,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CheatLogsMonitoringTab(
    logs: List<CheatLogEntity>,
    students: List<StudentEntity>,
    isSyncing: Boolean,
    exportedLogsJson: String?,
    onExportLogsJson: () -> Unit,
    onBuildLogsJson: suspend () -> String,
    onImportLogsJson: (String) -> Unit,
    onPullLogsFromServer: () -> Unit,
    onPullLogsQuietly: ((Result<Int>) -> Unit) -> Unit,
    onClearLogs: () -> Unit,
) {
    val examColors = LocalExamColors.current
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var searchQuery by remember { mutableStateOf("") }
    var selectedClassFilter by remember { mutableStateOf("ALL") }
    var selectedRoomFilter by remember { mutableStateOf("ALL") }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showImportLogDialog by remember { mutableStateOf(false) }
    var importLogText by remember { mutableStateOf("") }
    var logStatusNote by remember { mutableStateOf<String?>(null) }
    var liveMonitorEnabled by remember { mutableStateOf(false) }
    var liveMonitorStatus by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(liveMonitorEnabled) {
        if (!liveMonitorEnabled) {
            liveMonitorStatus = null
            return@LaunchedEffect
        }
        while (liveMonitorEnabled) {
            onPullLogsQuietly { result ->
                liveMonitorStatus = result.fold(
                    onSuccess = { added ->
                        if (added > 0) "LIVE aktif • +$added pelanggaran baru masuk!"
                        else "LIVE aktif • Terhubung ke server (menunggu pelanggaran baru)"
                    },
                    onFailure = { "LIVE aktif • Menunggu endpoint server log merespons..." }
                )
            }
            delay(5_000L)
        }
    }

    val saveLogsJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            coroutineScope.launch {
                val res = runCatching {
                    val json = onBuildLogsJson()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Tidak dapat menulis file tujuan")
                }
                logStatusNote = res.fold(
                    onSuccess = { "File log pelanggaran (.json) berhasil disimpan untuk diserahkan ke HP Admin." },
                    onFailure = { err -> "Gagal menyimpan file log: ${err.message}" }
                )
            }
        }
    }

    val openLogsFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val content = readTextFromDocumentUri(context, uri)
            if (!content.isNullOrBlank()) {
                onImportLogsJson(content)
                showImportLogDialog = false
                importLogText = ""
            } else {
                logStatusNote = "File log kosong atau tidak dapat dibaca."
            }
        }
    }

    val availableClasses = remember(logs, students) {
        (logs.map { it.className } + students.map { it.className })
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .sorted()
    }

    val availableRooms = remember(logs, students) {
        (logs.map { extractRoomLabel(it.roomInfo) } + students.map { extractRoomLabel(it.seatNumber) })
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .sorted()
    }

    val filtered = remember(logs, searchQuery, selectedClassFilter, selectedRoomFilter) {
        logs.filter { log ->
            val matchesClass = selectedClassFilter == "ALL" ||
                log.className.equals(selectedClassFilter, ignoreCase = true)
            val logRoom = extractRoomLabel(log.roomInfo)
            val matchesRoom = selectedRoomFilter == "ALL" ||
                logRoom.equals(selectedRoomFilter, ignoreCase = true) ||
                log.roomInfo.contains(selectedRoomFilter, ignoreCase = true)
            val matchesSearch = searchQuery.isBlank() ||
                log.nis.contains(searchQuery, ignoreCase = true) ||
                log.studentName.contains(searchQuery, ignoreCase = true) ||
                log.className.contains(searchQuery, ignoreCase = true) ||
                log.roomInfo.contains(searchQuery, ignoreCase = true) ||
                log.violationType.contains(searchQuery, ignoreCase = true)
            matchesClass && matchesRoom && matchesSearch
        }
    }

    val affectedStudentsCount = remember(filtered) { filtered.map { it.nis }.distinct().size }
    val dateFormatter = remember { SimpleDateFormat("dd MMM HH:mm:ss", Locale("id", "ID")) }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Bersihkan Semua Log?") },
            text = { Text("Seluruh riwayat pelanggaran siswa di perangkat ini akan dihapus permanen.") },
            confirmButton = {
                Button(
                    onClick = {
                        onClearLogs()
                        showClearConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = examColors.alert,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) {
                    Text("Hapus Semua")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Batal") }
            },
        )
    }

    if (showImportLogDialog) {
        AlertDialog(
            onDismissRequest = { showImportLogDialog = false },
            title = { Text("Impor Log Pelanggaran Siswa") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Pilih file .json yang diekspor dari HP siswa, atau tempel langsung isi pesan JSON log yang dikirim lewat WhatsApp/Bluetooth.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(
                        onClick = {
                            openLogsFileLauncher.launch(
                                arrayOf("application/json", "text/plain", "*/*")
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pick_log_file_button"),
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pilih File Log (.json)")
                    }
                    OutlinedTextField(
                        value = importLogText,
                        onValueChange = { importLogText = it },
                        label = { Text("Atau Tempel JSON Log di Sini") },
                        minLines = 4,
                        maxLines = 7,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("import_log_json_input"),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onImportLogsJson(importLogText)
                        importLogText = ""
                        showImportLogDialog = false
                    },
                    enabled = importLogText.isNotBlank(),
                    modifier = Modifier.testTag("confirm_import_log_button"),
                ) {
                    Text("Gabungkan Log")
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportLogDialog = false }) { Text("Batal") }
            },
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SummaryMetricCard(
                title = "Pelanggaran (Terfilter)",
                value = filtered.size.toString(),
                containerColor = if (filtered.isNotEmpty()) examColors.alertContainer else examColors.verifiedContainer,
                contentColor = if (filtered.isNotEmpty()) examColors.alert else examColors.verified,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            SummaryMetricCard(
                title = "Siswa Terdeteksi",
                value = affectedStudentsCount.toString(),
                containerColor = examColors.warningContainer,
                contentColor = examColors.warning,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (liveMonitorEnabled) examColors.verifiedContainer else MaterialTheme.colorScheme.surface,
            ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = if (liveMonitorEnabled) examColors.verified else MaterialTheme.colorScheme.primary,
                    )
                    Column {
                        Text(
                            text = "Pantau Real-Time (Auto 5 dtk)",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = liveMonitorStatus ?: "Tarik otomatis pelanggaran siswa dari server LAN / Internet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (liveMonitorEnabled) examColors.onVerifiedContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Switch(
                    checked = liveMonitorEnabled,
                    onCheckedChange = { liveMonitorEnabled = it },
                    modifier = Modifier.testTag("live_log_monitor_switch"),
                )
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val stackButtons = maxWidth < 300.dp
            if (stackButtons) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            coroutineScope.launch {
                                onExportLogsJson()
                                val jsonPayload = onBuildLogsJson()
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Rekap Log Kecurangan examManta")
                                    putExtra(Intent.EXTRA_TEXT, jsonPayload)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Bagikan Log JSON ke HP Admin"))
                            }
                        },
                        enabled = logs.isNotEmpty(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("export_logs_button"),
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Bagikan Log", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = { saveLogsJsonLauncher.launch("log_pelanggaran_exammanta.json") },
                        enabled = logs.isNotEmpty(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_logs_json_button"),
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Simpan .json", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                    Button(
                        onClick = { showImportLogDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("import_logs_button"),
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Impor Log", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = onPullLogsFromServer,
                        enabled = !isSyncing,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pull_logs_server_button"),
                    ) {
                        Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Tarik Server", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                coroutineScope.launch {
                                    onExportLogsJson()
                                    val jsonPayload = onBuildLogsJson()
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "Rekap Log Kecurangan examManta")
                                        putExtra(Intent.EXTRA_TEXT, jsonPayload)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Bagikan Log JSON ke HP Admin"))
                                }
                            },
                            enabled = logs.isNotEmpty(),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_logs_button"),
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Bagikan Log", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }

                        OutlinedButton(
                            onClick = { saveLogsJsonLauncher.launch("log_pelanggaran_exammanta.json") },
                            enabled = logs.isNotEmpty(),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_logs_json_button"),
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Simpan .json", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = { showImportLogDialog = true },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("import_logs_button"),
                        ) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Impor Log", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }

                        OutlinedButton(
                            onClick = onPullLogsFromServer,
                            enabled = !isSyncing,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pull_logs_server_button"),
                        ) {
                            Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Tarik Server", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        logStatusNote?.let { note ->
            Text(
                text = note,
                style = MaterialTheme.typography.bodySmall,
                color = examColors.verified,
            )
        }

        if (logs.isNotEmpty()) {
            OutlinedButton(
                onClick = { showClearConfirm = true },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = examColors.alert),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("clear_logs_button"),
            ) {
                Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Bersihkan Semua Log")
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = { Text("Cari NIS, Nama, Kelas, Ruang, atau Jenis Pelanggaran") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("log_search_input"),
        )

        // Filter Kelas
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Filter Kelas:",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = selectedClassFilter == "ALL",
                    onClick = { selectedClassFilter = "ALL" },
                    label = { Text("Semua Kelas") },
                    modifier = Modifier.testTag("log_filter_class_all"),
                )
                availableClasses.forEach { classLabel ->
                    FilterChip(
                        selected = selectedClassFilter == classLabel,
                        onClick = { selectedClassFilter = classLabel },
                        label = { Text(classLabel) },
                        modifier = Modifier.testTag("log_filter_class_$classLabel"),
                    )
                }
            }
        }

        // Filter Ruang
        if (availableRooms.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Filter Ruang:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = selectedRoomFilter == "ALL",
                        onClick = { selectedRoomFilter = "ALL" },
                        label = { Text("Semua Ruang") },
                        modifier = Modifier.testTag("log_filter_room_all"),
                    )
                    availableRooms.forEach { roomLabel ->
                        FilterChip(
                            selected = selectedRoomFilter == roomLabel,
                            onClick = { selectedRoomFilter = roomLabel },
                            label = { Text(roomLabel) },
                            modifier = Modifier.testTag("log_filter_room_$roomLabel"),
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            Card(shape = RoundedCornerShape(16.dp)) {
                Text(
                    text = if (logs.isEmpty()) {
                        "Belum ada catatan pelanggaran ujian. Sistem pemantau aktif."
                    } else {
                        "Tidak ada log pelanggaran untuk filter kelas/ruang yang dipilih."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(20.dp),
                )
            }
        } else {
            filtered.forEach { log ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = examColors.alertContainer,
                            ) {
                                Text(
                                    text = "${log.severity} • ${log.examMode}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = examColors.onAlertContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                            Text(
                                text = dateFormatter.format(Date(log.timestamp)),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = log.violationType,
                            style = MaterialTheme.typography.titleSmall,
                            color = examColors.alert,
                        )
                        Text(
                            text = "${log.studentName} • NIS ${log.nis} • ${log.className}" +
                                if (log.roomInfo.isNotBlank()) " (${log.roomInfo})" else "",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = log.details,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

private fun extractRoomLabel(roomInfo: String): String {
    val trimmed = roomInfo.trim()
    if (trimmed.isEmpty()) return ""
    return trimmed.substringBefore("/").trim()
}

@Composable
fun CentralSyncTab(
    config: SchoolConfig,
    isSyncing: Boolean,
    syncOutcome: SyncOutcome?,
    exportedBundleJson: String?,
    onSaveEndpoints: (String, String) -> Unit,
    onSyncNow: () -> Unit,
    onGenerateBundle: () -> Unit,
    onBuildBundleJson: suspend () -> String,
    onApplyBundleJson: (String) -> Unit,
) {
    val examColors = LocalExamColors.current
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    var syncUrl by remember(config) { mutableStateOf(config.syncEndpointUrl) }
    var logUrl by remember(config) { mutableStateOf(config.cheatLogEndpointUrl) }
    var importJsonInput by remember { mutableStateOf("") }
    var saveFileMessage by remember { mutableStateOf<String?>(null) }

    val saveConfigJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            coroutineScope.launch {
                val written = runCatching {
                    val json = onBuildBundleJson()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Tidak dapat membuka file tujuan")
                }
                saveFileMessage = written.fold(
                    onSuccess = { "File config.json berhasil disimpan & siap diunggah ke server sekolah." },
                    onFailure = { err -> "Gagal menyimpan config.json: ${err.message ?: "kesalahan penyimpanan"}" }
                )
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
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
                Text("Sinkronisasi Terpusat (Server Lokal / Cloud JSON)", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Setiap HP siswa mengambil pembaruan nama sekolah, logo, URL Moodle, dan data murid dari endpoint JSON di bawah ini dengan fallback cache Room lokal.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                OutlinedTextField(
                    value = syncUrl,
                    onValueChange = { syncUrl = it },
                    label = { Text("URL Endpoint Konfigurasi JSON") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = logUrl,
                    onValueChange = { logUrl = it },
                    label = { Text("URL Endpoint Upload Log Kecurangan") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    if (maxWidth < 300.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onSaveEndpoints(syncUrl, logUrl) },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Simpan URL", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            }
                            Button(
                                onClick = {
                                    onSaveEndpoints(syncUrl, logUrl)
                                    onSyncNow()
                                },
                                enabled = !isSyncing,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_sync_now_button"),
                            ) {
                                if (isSyncing) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                                Spacer(Modifier.width(6.dp))
                                Text("Sinkronkan", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = { onSaveEndpoints(syncUrl, logUrl) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Simpan URL", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            }
                            Button(
                                onClick = {
                                    onSaveEndpoints(syncUrl, logUrl)
                                    onSyncNow()
                                },
                                enabled = !isSyncing,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("admin_sync_now_button"),
                            ) {
                                if (isSyncing) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                                Spacer(Modifier.width(6.dp))
                                Text("Sinkronkan", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }

                syncOutcome?.let { outcome ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (outcome.success) examColors.verifiedContainer else examColors.warningContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = outcome.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (outcome.success) examColors.onVerifiedContainer else examColors.onWarningContainer,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }
        }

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
                Text("Distribusi Paket JSON (Tanpa Server Aktif)", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Ekspor konfigurasi saat ini ke JSON untuk di-host di server LAN sekolah (`config.json`) atau tempel JSON pada perangkat siswa.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    if (maxWidth < 310.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onGenerateBundle,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Lihat JSON", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            }
                            Button(
                                onClick = { saveConfigJsonLauncher.launch("config.json") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("save_config_json_button"),
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Simpan config.json", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = onGenerateBundle,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Lihat JSON", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            }
                            Button(
                                onClick = { saveConfigJsonLauncher.launch("config.json") },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("save_config_json_button"),
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Simpan config.json", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }

                saveFileMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = examColors.verified,
                    )
                }

                if (!exportedBundleJson.isNullOrBlank()) {
                    OutlinedTextField(
                        value = exportedBundleJson,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("JSON Siap Distribusi") },
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = { clipboard.setText(AnnotatedString(exportedBundleJson)) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Salin JSON ke Clipboard")
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                OutlinedTextField(
                    value = importJsonInput,
                    onValueChange = { importJsonInput = it },
                    label = { Text("Tempel Paket JSON untuk Terapkan") },
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = {
                        onApplyBundleJson(importJsonInput)
                        importJsonInput = ""
                    },
                    enabled = importJsonInput.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Terapkan Paket JSON")
                }
            }
        }
    }
}

@Composable
private fun SummaryMetricCard(
    title: String,
    value: String,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(text = title, style = MaterialTheme.typography.labelMedium, color = contentColor)
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = contentColor,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun StudentEditorDialog(
    initial: StudentEntity?,
    onSave: (StudentEntity) -> Unit,
    onDismiss: () -> Unit,
) {
    var nis by remember { mutableStateOf(initial?.nis ?: "") }
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var className by remember { mutableStateOf(initial?.className ?: "") }
    var gradeLevel by remember { mutableStateOf(initial?.gradeLevel ?: "X") }
    var gender by remember { mutableStateOf(initial?.gender ?: "Laki-laki") }
    var seatNumber by remember { mutableStateOf(initial?.seatNumber ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Tambah Data Siswa" else "Edit Data Siswa") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = nis,
                    onValueChange = { nis = it },
                    label = { Text("NIS (no_induk)") },
                    enabled = initial == null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Lengkap") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = className,
                    onValueChange = { className = it },
                    label = { Text("Kelas (mis. XI IPA 1)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf("X", "XI", "XII").forEach { g ->
                        FilterChip(
                            selected = gradeLevel == g,
                            onClick = { gradeLevel = g },
                            label = { Text("Jenjang $g", maxLines = 1, softWrap = false) },
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("Laki-laki", "Perempuan").forEach { jk ->
                        FilterChip(
                            selected = gender == jk,
                            onClick = { gender = jk },
                            label = { Text(jk, maxLines = 1, softWrap = false) },
                        )
                    }
                }
                OutlinedTextField(
                    value = seatNumber,
                    onValueChange = { seatNumber = it },
                    label = { Text("Ruang / No. Absen (Opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (nis.isNotBlank() && name.isNotBlank() && className.isNotBlank()) {
                        onSave(
                            StudentEntity(
                                nis = nis.trim(),
                                name = name.trim(),
                                gradeLevel = gradeLevel,
                                className = className.trim(),
                                gender = gender,
                                seatNumber = seatNumber.trim(),
                            )
                        )
                    }
                },
                enabled = nis.isNotBlank() && name.isNotBlank() && className.isNotBlank(),
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        },
    )
}

@Composable
private fun CsvImportDialog(
    onImport: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var csvText by remember {
        mutableStateOf(
            "NIS,Nama,Kelas,Jenjang,JenisKelamin,Ruang\n" +
                "240199,Fajar Maulana,X-C,X,Laki-laki,R.02 / Absen 05\n" +
                "230299,Aulia Rahmawati,XI IPA 3,XI,Perempuan,R.06 / Absen 12\n" +
                "220399,Dimas Prasetyo,XII IPS 1,XII,Laki-laki,R.10 / Absen 08"
        )
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val loaded = readTextFromDocumentUri(context, uri)
            if (!loaded.isNullOrBlank()) {
                csvText = loaded
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Input Cepat / Upload File Siswa") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Pilih file CSV/TXT/JSON dari penyimpanan HP atau tempel langsung dari Excel/Google Sheets.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            filePickerLauncher.launch(
                                arrayOf("text/*", "text/csv", "text/comma-separated-values", "application/json", "*/*")
                            )
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dialog_pick_file_button"),
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Pilih File", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = {
                            val templateCsv = "NIS,Nama,Kelas,Jenjang,JenisKelamin,Ruang\n" +
                                "240101,Ahmad Fauzi Pratama,X-A,X,Laki-laki,R.01 / Absen 01\n" +
                                "230202,Nadia Putri Khairunnisa,XI IPS 2,XI,Perempuan,R.05 / Absen 19\n"
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/csv"
                                putExtra(Intent.EXTRA_SUBJECT, "template_siswa_examManta.csv")
                                putExtra(Intent.EXTRA_TEXT, templateCsv)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Simpan / Bagikan Template CSV"))
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("share_csv_template_button"),
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Template", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                }
                Text(
                    text = "Format kolom: NIS,Nama,Kelas,Jenjang(X/XI/XII),JenisKelamin(L/P),Ruang",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = csvText,
                    onValueChange = { csvText = it },
                    minLines = 5,
                    maxLines = 8,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("csv_paste_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onImport(csvText) },
                enabled = csvText.isNotBlank(),
                modifier = Modifier.testTag("confirm_csv_import_button"),
            ) {
                Text("Impor Data")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        },
    )
}

private fun readTextFromDocumentUri(context: Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            stream.bufferedReader(Charsets.UTF_8).readText()
        }
    }.getOrNull()
}

private fun copyLogoToInternalStorage(context: Context, sourceUri: Uri): String? {
    return runCatching {
        val targetFile = File(context.filesDir, "school_logo_custom_${System.currentTimeMillis()}.jpg")
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            targetFile.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        Uri.fromFile(targetFile).toString()
    }.getOrNull()
}
