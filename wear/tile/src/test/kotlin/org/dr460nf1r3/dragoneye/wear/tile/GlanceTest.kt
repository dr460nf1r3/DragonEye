package org.dr460nf1r3.dragoneye.wear.tile

import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.wear.PhoneData
import org.dr460nf1r3.dragoneye.core.wear.WatchAlert
import org.dr460nf1r3.dragoneye.core.wear.WatchState
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_WATCH_ALERT
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_WATCH_ALERTS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration

class GlanceTest {
    @Test
    fun `the active profile is shown, with its name unless it is surely the only one`() {
        val other = SAMPLE_WATCH_ALERTS.copy(profile = ProfileId("other"), name = "Other", isActive = false)
        val single = listOf(SAMPLE_WATCH_ALERTS)

        assertNull(PhoneData.Alerts(single).toGlance(READ_AT).profile)
        assertEquals("Home", PhoneData.Alerts(single + other).toGlance(READ_AT).profile)
        assertEquals("Home", PhoneData.Alerts(single, isComplete = false).toGlance(READ_AT).profile)
    }

    @Test
    fun `a silenced alert is not the worst one`() {
        val active = SAMPLE_WATCH_ALERT.copy(name = "Slow", severity = AlertSeverity.WARNING)

        assertEquals(active, worstOf(listOf(active, SAMPLE_WATCH_ALERT.copy(isSilenced = true))))
        assertNull(worstOf(listOf(SAMPLE_WATCH_ALERT.copy(isSilenced = true))))
        assertNull("app lock", worstOf(alerts = null))
    }

    @Test
    fun `the data becomes old half an hour after a good answer`() {
        val next = checkNotNull(COUNTS.next)

        assertEquals(READ_AT + Duration.ofMinutes(30), next.from)
        assertTrue(next.state is WatchState.Old)
        assertNull(SAMPLE_WATCH_ALERTS.glance(now = next.from).next)
        assertNull(SAMPLE_WATCH_ALERTS.glance(problem = ReadProblem.UNREACHABLE).next)
    }

    private fun worstOf(alerts: List<WatchAlert>?) = (watchAlerts(alerts).glance().state as WatchState.Known).worst
}
