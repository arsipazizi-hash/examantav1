package com.digistudio.exammanta

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.digistudio.exammanta.data.model.ExamMode
import com.digistudio.exammanta.data.model.GradeLevel
import com.digistudio.exammanta.data.model.NetworkStatus
import com.digistudio.exammanta.data.model.SchoolConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `app name matches examManta`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("examManta", appName)
  }

  @Test
  fun `school config resolves grade and mode moodle endpoints accurately`() {
    val config = SchoolConfig()
    assertEquals("http://192.168.10.10/moodle-x", config.resolveMoodleUrl(GradeLevel.X, ExamMode.OFFLINE_LAN))
    assertEquals("http://192.168.10.11/moodle-xi", config.resolveMoodleUrl(GradeLevel.XI, ExamMode.OFFLINE_LAN))
    assertEquals("http://192.168.10.12/moodle-xii", config.resolveMoodleUrl(GradeLevel.XII, ExamMode.OFFLINE_LAN))
    assertEquals("https://cbt-x.mankotamojokerto.sch.id", config.resolveMoodleUrl(GradeLevel.X, ExamMode.ONLINE_INTERNET))
    assertEquals("https://cbt-xi.mankotamojokerto.sch.id", config.resolveMoodleUrl(GradeLevel.XI, ExamMode.ONLINE_INTERNET))
    assertEquals("https://cbt-xii.mankotamojokerto.sch.id", config.resolveMoodleUrl(GradeLevel.XII, ExamMode.ONLINE_INTERNET))
  }

  @Test
  fun `offline lan mode blocks entry when cellular data is active`() {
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
  fun `online mode allows cellular or wifi when internet validated and server reachable`() {
    val onlineCellularStatus = NetworkStatus(
      wifiConnected = false,
      cellularConnected = true,
      internetValidated = true,
      serverReachable = true,
    )
    assertTrue(onlineCellularStatus.isReadyForMode(ExamMode.ONLINE_INTERNET))
    assertFalse(onlineCellularStatus.hasIllegalCellularInOfflineMode(ExamMode.ONLINE_INTERNET))
  }
}
