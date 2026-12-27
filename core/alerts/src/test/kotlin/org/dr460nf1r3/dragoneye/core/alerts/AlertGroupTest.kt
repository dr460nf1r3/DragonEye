package org.dr460nf1r3.dragoneye.core.alerts

import org.junit.Assert.assertEquals
import org.junit.Test

class AlertGroupTest {
    private val nodeWarning = alert("job" to "node", "zone" to "eu", "severity" to "warning")
    private val nodeCritical = alert("job" to "node", "zone" to "us", "severity" to "critical")
    private val olderWarning = alert("job" to "web", "severity" to "warning", startedAt = NOW.minusSeconds(60))
    private val withoutJob = alert("severity" to "warning", startedAt = NOW.plusSeconds(60))

    @Test
    fun `puts the alerts with the same values into one group and the worst group first`() {
        val groups = listOf(olderWarning, nodeWarning, withoutJob, nodeCritical).groupedBy(listOf("job"))

        val expected =
            listOf(
                AlertGroup(mapOf("job" to "node"), receiver = null, listOf(nodeCritical, nodeWarning)),
                AlertGroup(emptyMap(), receiver = null, listOf(withoutJob)),
                AlertGroup(mapOf("job" to "web"), receiver = null, listOf(olderWarning)),
            )
        assertEquals(expected, groups)
    }

    @Test
    fun `no label gives one group`() {
        val group = listOf(nodeWarning, olderWarning).groupedBy(emptyList()).single()

        assertEquals(2, group.alerts.size)
        assertEquals(emptyList<AlertGroup>(), emptyList<Alert>().groupedBy(emptyList()))
    }
}
