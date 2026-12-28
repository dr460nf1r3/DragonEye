package org.dr460nf1r3.dragoneye.core.alerts

import org.junit.Assert.assertEquals
import org.junit.Test

class ActiveAlertsTest {
    @Test
    fun `counts what needs attention, the worst severity first`() {
        val alerts =
            listOf(
                alert("severity" to "info"),
                alert("severity" to "warning", state = AlertState.UNPROCESSED),
                alert("severity" to "critical"),
                alert("severity" to "critical"),
                alert("severity" to "critical", state = AlertState.SILENCED),
                alert("severity" to "warning", state = AlertState.INHIBITED),
                alert("severity" to "warning", state = AlertState.MUTED),
            )

        val expected = listOf(AlertSeverity.CRITICAL to 2, AlertSeverity.WARNING to 1, AlertSeverity.INFO to 1)
        assertEquals(expected, alerts.activeBySeverity().toList())
    }
}
