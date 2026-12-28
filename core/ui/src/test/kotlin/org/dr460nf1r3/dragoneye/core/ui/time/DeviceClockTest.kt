package org.dr460nf1r3.dragoneye.core.ui.time

import android.content.Intent
import android.provider.Settings
import androidx.compose.material3.Text
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.shadows.ShadowLooper
import java.time.Instant
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
class DeviceClockTest {
    @get:Rule
    val compose = createComposeRule()

    private val application = RuntimeEnvironment.getApplication()
    private val before = TimeZone.getDefault()
    private val now = Instant.parse("2026-12-27T14:30:00Z")

    @Before
    fun startInUtc() {
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
    }

    @After
    fun restoreZone() {
        TimeZone.setDefault(before)
    }

    @Test
    fun `a new zone changes the times of an open screen`() {
        show()
        compose.onNodeWithText("2:30\u202fPM").assertExists()

        TimeZone.setDefault(TimeZone.getTimeZone("Europe/Berlin"))
        announce(Intent.ACTION_TIMEZONE_CHANGED)

        compose.onNodeWithText("3:30\u202fPM").assertExists()
    }

    @Test
    fun `the setting for 24 hours changes the times of an open screen`() {
        show()

        Settings.System.putString(application.contentResolver, Settings.System.TIME_12_24, "24")
        announce(Intent.ACTION_TIME_CHANGED)

        compose.onNodeWithText("14:30").assertExists()
    }

    private fun show() {
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = true) { Text(ShownTime(now, deviceZone()).moment(now)) }
        }
        compose.waitForIdle()
    }

    private fun announce(action: String) {
        application.sendBroadcast(Intent(action))
        ShadowLooper.idleMainLooper()
        compose.waitForIdle()
    }
}
