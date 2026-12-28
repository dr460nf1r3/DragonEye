package org.dr460nf1r3.dragoneye.wear.app

import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.wear.WatchAlerts
import org.dr460nf1r3.dragoneye.core.wear.WatchAnswer
import org.dr460nf1r3.dragoneye.core.wear.WatchRequest
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_WATCH_ALERTS
import org.dr460nf1r3.dragoneye.testing.screens.WATCH_LARGE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Duration

private const val DISK = "DiskFull"

/** The watch hangs at an arm that everybody can see, and its display stays on with little power. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = WATCH_LARGE)
class WatchAppAmbientTest : WatchAppUser() {
    @Test
    fun `the dimmed display has the counts and no name, and the open alert comes back`() {
        tap(DISK)
        shows("The disk of db-1 is full")

        ambient.dim()
        shows("Critical: 1")
        listOf(DISK, "db-1", "Acknowledge", "Home").forEach { hides(it) }

        ambient.wake()
        shows("The disk of db-1 is full")
    }

    @Test
    fun `the display changes only when Wear OS wakes the app`() {
        ambient.dim()
        shows("Critical: 1")
        show(SAMPLE_WATCH_ALERTS.withCritical(7))
        shows("Critical: 1")

        tick()
        shows("Critical: 7")

        clock.pass(Duration.ofMinutes(31))
        tick()
        compose.onNode(hasText("Old, as of", substring = true)).assertExists()
    }

    @Test
    fun `the undo has no ring on the dimmed display and still works after it`() {
        tap(DISK)
        tap("Acknowledge")
        ambient.dim()
        answer(WatchAnswer.Silenced)
        assertEquals("the user feels the result", listOf(HapticFeedbackType.Confirm), haptics.felt)
        compose.onNode(hasContentDescription("seconds left to undo", substring = true)).assertDoesNotExist()
        hides("Undo")

        pass(Duration.ofSeconds(3))
        ambient.wake()
        tap("Undo")
        assertTrue(phone.requests.last() is WatchRequest.Undo)
        assertEquals("the result has one haptic", 1, haptics.felt.size)
    }

    @Test
    fun `the undo ends while the display is dimmed`() {
        tap(DISK)
        tap("Acknowledge")
        answer(WatchAnswer.Silenced)
        ambient.dim()
        pass(Duration.ofSeconds(11))
        ambient.wake()

        shows("The disk of db-1 is full")
        hides("Undo")
    }

    @Test
    fun `a look at the watch asks for new data and shows the age of the old one`() {
        ambient.dim()
        clock.pass(Duration.ofMinutes(31))
        compose.waitForIdle()
        assertEquals(emptyList<Any>(), phone.requests)

        ambient.wake()
        compose.onNode(hasText("Old, as of", substring = true)).assertExists()
        assertEquals(listOf(WatchRequest.Refresh(SAMPLE_WATCH_ALERTS.profile)), phone.requests)
    }

    private fun tick() {
        ambient.tick()
        compose.waitForIdle()
    }

    private fun WatchAlerts.withCritical(count: Int): WatchAlerts {
        val last = reading.last!!
        val content = last.value.copy(counts = mapOf(AlertSeverity.CRITICAL to count))
        return copy(reading = reading.copy(last = last.copy(value = content)))
    }
}
