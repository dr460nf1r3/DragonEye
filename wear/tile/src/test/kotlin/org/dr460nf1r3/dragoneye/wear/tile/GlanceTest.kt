package org.dr460nf1r3.dragoneye.wear.tile

import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.model.Reading
import org.dr460nf1r3.dragoneye.core.wear.PhoneData
import org.dr460nf1r3.dragoneye.core.wear.WatchAlert
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_WATCH_ALERT
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_WATCH_ALERTS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Duration
import java.time.Instant

class GlanceTest {
    private val now = READ_AT + Duration.ofMinutes(1)

    @Test
    fun `without data, the reason is what the user can do`() {
        val never = SAMPLE_WATCH_ALERTS.copy(reading = Reading())
        val signedOut = never.copy(reading = Reading(problem = ReadProblem.SIGNED_OUT))

        assertEquals(Glance.Message(R.string.tile_missing), PhoneData.Missing.toGlance(now))
        assertEquals(Glance.Message(R.string.tile_update_phone), PhoneData.UpdatePhone.toGlance(now))
        assertEquals(Glance.Message(R.string.tile_update_watch), PhoneData.UpdateWatch.toGlance(now))
        assertEquals(Glance.Message(R.string.tile_no_data), PhoneData.Alerts(listOf(never)).toGlance(now))
        assertEquals(Glance.Message(R.string.tile_signed_out), PhoneData.Alerts(listOf(signedOut)).toGlance(now))
    }

    @Test
    fun `the active profile is shown, with its name only if there is another one`() {
        val other = SAMPLE_WATCH_ALERTS.copy(profile = ProfileId("other"), name = "Other", isActive = false)

        assertNull(glance().profile)
        assertEquals(SAMPLE_WATCH_ALERTS.name, counts(PhoneData.Alerts(listOf(SAMPLE_WATCH_ALERTS, other))).profile)
    }

    @Test
    fun `a silenced alert is not the worst one`() {
        val active = SAMPLE_WATCH_ALERT.copy(name = "Slow", severity = AlertSeverity.WARNING)

        assertEquals(active, glance(alerts = listOf(active, SAMPLE_WATCH_ALERT.copy(isSilenced = true))).worst)
        assertNull(glance(alerts = listOf(SAMPLE_WATCH_ALERT.copy(isSilenced = true))).worst)
    }

    @Test
    fun `the app lock leaves the counts`() {
        val locked = glance(alerts = null)

        assertNull(locked.worst)
        assertEquals(SEVERAL, locked.active)
        assertEquals(135, locked.total)
    }

    @Test
    fun `the counts are current for half an hour after a good answer`() {
        val end = READ_AT + Duration.ofMinutes(30)

        assertEquals(end, glance().currentUntil)
        assertNull(glance(now = end).currentUntil)
        assertNull(glance(problem = ReadProblem.UNREACHABLE).currentUntil)
    }

    private fun glance(
        alerts: List<WatchAlert>? = listOf(SAMPLE_WATCH_ALERT),
        problem: ReadProblem? = null,
        now: Instant = this.now,
    ) = counts(PhoneData.Alerts(listOf(watchAlerts(alerts, problem))), now)

    private fun counts(
        data: PhoneData,
        now: Instant = this.now,
    ) = data.toGlance(now) as Glance.Counts
}
