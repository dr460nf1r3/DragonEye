package org.dr460nf1r3.dragoneye.core.alerts

import org.junit.Assert.assertEquals
import org.junit.Test

class AlertTextTest {
    @Test
    fun `an alert with a missing or empty name has no name`() {
        val names =
            listOf(alert("alertname" to "Disk"), alert("alertname" to ""), alert("job" to "node")).map { it.name }

        assertEquals(listOf("Disk", null, null), names)
    }

    @Test
    fun `the summary is the first text that the author of the rule wrote`() {
        fun summaryOf(vararg annotations: Pair<String, String>) =
            alert().copy(annotations = annotations.toMap()).summary

        assertEquals("Full", summaryOf("message" to "Old", "description" to "Long", "summary" to "Full"))
        assertEquals("Long", summaryOf("message" to "Old", "description" to "Long", "summary" to ""))
        assertEquals("Old", summaryOf("message" to "Old", "runbook_url" to "https://runbook"))
        assertEquals(null, summaryOf("runbook_url" to "https://runbook"))
    }

    @Test
    fun `an occurrence has the texts and the severity of its alert`() {
        val occurrence =
            AlertOccurrence(
                id = 1,
                fingerprint = Fingerprint("disk"),
                labels = mapOf("alertname" to "Disk", "severity" to "page"),
                annotations = mapOf("summary" to "Full"),
                startedAt = NOW,
                resolvedAt = null,
                notifiedAt = NOW,
                generatorUrl = null,
            )

        assertEquals("Disk", occurrence.name)
        assertEquals("Full", occurrence.summary)
        assertEquals(AlertSeverity.CRITICAL, occurrence.severity)
    }
}
