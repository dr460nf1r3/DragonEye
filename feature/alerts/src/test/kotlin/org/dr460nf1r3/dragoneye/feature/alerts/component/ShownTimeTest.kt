package org.dr460nf1r3.dragoneye.feature.alerts.component

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.dr460nf1r3.dragoneye.feature.alerts.NOW
import org.dr460nf1r3.dragoneye.feature.alerts.action.nextAfter
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
class ShownTimeTest {
    @get:Rule
    val compose = createComposeRule()

    private val berlin = ZoneId.of("Europe/Berlin")
    private val time = ShownTime(now = NOW, zone = berlin)

    @Test
    fun `a moment has the zone of the user, and the date if it is another day`() {
        compose.setContent {
            Text("a " + time.moment(NOW))
            Text("b " + time.moment(Instant.parse("2026-03-10T23:30:00Z")))
        }

        compose.onNodeWithText("a 1:00\u202fPM").assertIsDisplayed()
        compose.onNodeWithText("Mar 11", substring = true).assertIsDisplayed()
    }

    @Test
    fun `a length has at most two units`() {
        compose.setContent {
            Text(Duration.parse("P1DT3H20M").text())
            Text(Duration.ofHours(2).text())
            Text(Duration.ofSeconds(42).text())
        }

        listOf("1 day, 3 hr", "2 hr", "42 sec").forEach { compose.onNodeWithText(it).assertIsDisplayed() }
    }

    @Test
    fun `an end before the time of now is tomorrow, also when the clock changes`() {
        val evening = Instant.parse("2026-03-28T20:00:00Z")

        assertEquals(Instant.parse("2026-03-28T21:30:00Z"), LocalTime.of(22, 30).nextAfter(evening, berlin))
        assertEquals(Instant.parse("2026-03-29T06:00:00Z"), LocalTime.of(8, 0).nextAfter(evening, berlin))
        assertEquals(Instant.parse("2026-03-29T19:00:00Z"), LocalTime.of(21, 0).nextAfter(evening, berlin))
    }
}
