package org.dr460nf1r3.dragoneye.core.alerts

import org.junit.Assert.assertEquals
import org.junit.Test

class AlertFilterTest {
    private val disk = alert("alertname" to "Disk", "severity" to "critical")
    private val load = alert("alertname" to "Load", "severity" to "warning", state = AlertState.SILENCED)
    private val backup = alert("alertname" to "Backup", receivers = listOf("mail", "chat"))
    private val alerts = listOf(disk, load, backup)

    @Test
    fun `an empty filter accepts each alert`() {
        assertEquals(alerts, alerts.filter(AlertFilter()::accepts))
    }

    @Test
    fun `each part of the filter removes alerts`() {
        assertEquals(listOf(load), accepted(AlertFilter(states = setOf(AlertState.SILENCED))))
        assertEquals(listOf(disk), accepted(AlertFilter(severities = setOf(AlertSeverity.CRITICAL))))
        assertEquals(listOf(backup), accepted(AlertFilter(severities = setOf(AlertSeverity.OTHER))))
        assertEquals(listOf(backup), accepted(AlertFilter(receivers = setOf("chat"))))
        assertEquals(listOf(load), accepted(AlertFilter(matchers = listOf("alertname" equalTo "Load"))))
    }

    @Test
    fun `an alert must pass all parts`() {
        val filter = AlertFilter(states = setOf(AlertState.ACTIVE), severities = setOf(AlertSeverity.WARNING))

        assertEquals(emptyList<Alert>(), accepted(filter))
    }

    @Test
    fun `reads the usual names of a severity`() {
        val names = listOf("critical", "Page", "error", "warning", "info", "none", "gold")

        val severities = names.map { alert("severity" to it).severity }

        val expected =
            List(3) { AlertSeverity.CRITICAL } + AlertSeverity.WARNING + AlertSeverity.INFO +
                List(2) { AlertSeverity.OTHER }
        assertEquals(expected, severities)
    }

    private fun accepted(filter: AlertFilter) = alerts.filter(filter::accepts)
}
