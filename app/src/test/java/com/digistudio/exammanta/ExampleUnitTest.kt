package com.digistudio.exammanta

import com.digistudio.exammanta.data.model.ExamAuthPolicy
import com.digistudio.exammanta.data.model.ExamMode
import com.digistudio.exammanta.data.model.GradeLevel
import com.digistudio.exammanta.data.model.NetworkStatus
import com.digistudio.exammanta.data.model.SchoolConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

  @Test
  fun schoolConfig_resolvesGradeAndModeMoodleEndpoints() {
    val config = SchoolConfig()
    assertEquals("http://192.168.10.10/moodle-x", config.resolveMoodleUrl(GradeLevel.X, ExamMode.OFFLINE_LAN))
    assertEquals("http://192.168.10.11/moodle-xi", config.resolveMoodleUrl(GradeLevel.XI, ExamMode.OFFLINE_LAN))
    assertEquals("http://192.168.10.12/moodle-xii", config.resolveMoodleUrl(GradeLevel.XII, ExamMode.OFFLINE_LAN))
    assertEquals("https://cbt-x.mankotamojokerto.sch.id", config.resolveMoodleUrl(GradeLevel.X, ExamMode.ONLINE_INTERNET))
    assertEquals("https://cbt-xi.mankotamojokerto.sch.id", config.resolveMoodleUrl(GradeLevel.XI, ExamMode.ONLINE_INTERNET))
    assertEquals("https://cbt-xii.mankotamojokerto.sch.id", config.resolveMoodleUrl(GradeLevel.XII, ExamMode.ONLINE_INTERNET))
  }

  @Test
  fun offlineLanMode_blocksEntryWhenCellularDataIsActive() {
    val cellularActiveStatus = NetworkStatus(
      wifiConnected = true,
      cellularConnected = true,
      serverReachable = true,
    )
    assertTrue(cellularActiveStatus.hasIllegalCellularInOfflineMode(ExamMode.OFFLINE_LAN))
    assertFalse(cellularActiveStatus.isReadyForMode(ExamMode.OFFLINE_LAN))

    val cleanLanStatus = cellularActiveStatus.copy(cellularConnected = false)
    assertFalse(cleanLanStatus.hasIllegalCellularInOfflineMode(ExamMode.OFFLINE_LAN))
    assertTrue(cleanLanStatus.isReadyForMode(ExamMode.OFFLINE_LAN))
  }

  @Test
  fun onlineMode_allowsCellularOrWifiWhenInternetValidatedAndServerReachable() {
    val onlineCellularStatus = NetworkStatus(
      wifiConnected = false,
      cellularConnected = true,
      internetValidated = true,
      serverReachable = true,
    )
    assertTrue(onlineCellularStatus.isReadyForMode(ExamMode.ONLINE_INTERNET))
    assertFalse(onlineCellularStatus.hasIllegalCellularInOfflineMode(ExamMode.ONLINE_INTERNET))
  }

  @Test
  fun gradeLevel_parsesClassPrefixesAccurately() {
    assertEquals(GradeLevel.X, GradeLevel.fromString("X-A"))
    assertEquals(GradeLevel.XI, GradeLevel.fromString("XI IPA 1"))
    assertEquals(GradeLevel.XII, GradeLevel.fromString("XII Keagamaan"))
  }

  @Test
  fun authPolicy_separatesSuperAdminAdminAndProctorRoles() {
    val config = SchoolConfig(
      adminPassword = "customAdmin99",
      proctorPassword = "proctor777",
    )

    // Super admin unlocks admin settings even when adminPassword changed
    assertTrue(ExamAuthPolicy.verifyAdminAccess("azimut08", config))
    // Regular admin unlocks admin settings
    assertTrue(ExamAuthPolicy.verifyAdminAccess("customAdmin99", config))
    // Proctor password CANNOT open admin settings
    assertFalse(ExamAuthPolicy.verifyAdminAccess("proctor777", config))

    // Proctor password unlocks exam exit
    assertTrue(ExamAuthPolicy.verifyProctorExit("proctor777", config))
    // Regular admin password does NOT act as proctor exit unless super admin
    assertFalse(ExamAuthPolicy.verifyProctorExit("customAdmin99", config))
  }

  @Test
  fun studentImportParser_handlesCsvSemicolonTabAndJson() {
    val excelSemicolon = "\uFEFFNIS;Nama;Kelas;Jenjang;JenisKelamin;Ruang\n" +
      "\"240501\";\"Rina Kartika\";\"X-D\";\"X\";\"P\";\"R.03 / Absen 02\"\n" +
      "230502\t\"Budi Santoso\"\t\"XI IPA 2\"\tXI\tL\tR.07"
    val parsedCsv = com.digistudio.exammanta.data.repository.StudentImportParser.parseRawContent(excelSemicolon)
    assertEquals(2, parsedCsv.size)
    assertEquals("240501", parsedCsv[0].nis)
    assertEquals("Perempuan", parsedCsv[0].gender)
    assertEquals("R.03 / Absen 02", parsedCsv[0].seatNumber)
    assertEquals("Laki-laki", parsedCsv[1].gender)

    val jsonArray = """
      [
        {"nis":"220888","name":"Dewi Lestari","gradeLevel":"XII","className":"XII IPS 1","gender":"Perempuan","seatNumber":"R.09"}
      ]
    """.trimIndent()
    val parsedJson = com.digistudio.exammanta.data.repository.StudentImportParser.parseRawContent(jsonArray)
    assertEquals(1, parsedJson.size)
    assertEquals("Dewi Lestari", parsedJson[0].name)
    assertEquals("XII", parsedJson[0].gradeLevel)
  }

  @Test
  fun themeMode_parsesStoredLightDarkAndSystemDefaults() {
    assertEquals(com.digistudio.exammanta.data.local.ThemeMode.LIGHT, com.digistudio.exammanta.data.local.ThemeMode.fromStored("LIGHT"))
    assertEquals(com.digistudio.exammanta.data.local.ThemeMode.DARK, com.digistudio.exammanta.data.local.ThemeMode.fromStored("dark"))
    assertEquals(com.digistudio.exammanta.data.local.ThemeMode.SYSTEM, com.digistudio.exammanta.data.local.ThemeMode.fromStored(null))
    assertEquals(com.digistudio.exammanta.data.local.ThemeMode.SYSTEM, com.digistudio.exammanta.data.local.ThemeMode.fromStored("unknown"))
  }

  @Test
  fun examSyncService_parsesCheatLogBatchAndRawArray() {
    val service = com.digistudio.exammanta.data.remote.ExamSyncService()
    val batchJson = """
      {
        "schoolName": "MAN KOTA MOJOKERTO",
        "exportedAt": 1700000000000,
        "logs": [
          {
            "timestamp": 1700000001000,
            "nis": "240101",
            "studentName": "Ahmad Fauzi Pratama",
            "className": "X-A",
            "roomInfo": "R.01",
            "violationType": "Percobaan Keluar / Pindah Aplikasi",
            "severity": "TINGGI",
            "details": "Tekan Home",
            "examMode": "OFFLINE LAN"
          }
        ]
      }
    """.trimIndent()
    val parsedBatch = service.parseCheatLogBatch(batchJson)
    assertEquals(1, parsedBatch?.size)
    assertEquals("240101", parsedBatch?.first()?.nis)

    val arrayJson = """
      [
        {
          "timestamp": 1700000002000,
          "nis": "230201",
          "studentName": "Muhammad Rizky",
          "className": "XI IPA 1",
          "roomInfo": "R.04",
          "violationType": "Manipulasi Jaringan / Paket Data Aktif",
          "severity": "TINGGI",
          "details": "Paket data menyala",
          "examMode": "OFFLINE LAN"
        }
      ]
    """.trimIndent()
    val parsedArray = service.parseCheatLogBatch(arrayJson)
    assertEquals(1, parsedArray?.size)
    assertEquals("230201", parsedArray?.first()?.nis)
  }

  @Test
  fun examSyncService_probeFailureDoesNotLeakTargetLinkOrIp() = kotlinx.coroutines.runBlocking {
    val service = com.digistudio.exammanta.data.remote.ExamSyncService()
    val probe = service.probeServerReachability("http://127.0.0.1:1/moodle-secret")
    assertFalse(probe.reachable)
    assertFalse(probe.message.contains("http://"))
    assertFalse(probe.message.contains("127.0.0.1"))
    assertFalse(probe.message.contains("moodle-secret"))
  }

  @Test
  fun violationAlertPolicy_keepsViolationBannerEnabledForStudents() {
    assertTrue(com.digistudio.exammanta.data.model.ViolationAlertPolicy.shouldShowAlertBanner(com.digistudio.exammanta.data.model.ViolationType.APP_SWITCH_ATTEMPT))
    assertTrue(com.digistudio.exammanta.data.model.ViolationAlertPolicy.shouldShowAlertBanner(com.digistudio.exammanta.data.model.ViolationType.FOCUS_LOST))
    assertTrue(com.digistudio.exammanta.data.model.ViolationAlertPolicy.shouldShowAlertBanner(com.digistudio.exammanta.data.model.ViolationType.BACK_NAVIGATION_ATTEMPT))
    assertTrue(com.digistudio.exammanta.data.model.ViolationAlertPolicy.shouldShowAlertBanner(com.digistudio.exammanta.data.model.ViolationType.NETWORK_TAMPERING))
  }
}
