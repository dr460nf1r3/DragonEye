package org.dr460nf1r3.dragoneye.core.wear

import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.model.Dated
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.model.Reading
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_WATCH_ALERTS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration

// Google says 100 KB and not which one.
private const val DATA_LAYER_LIMIT = 100_000

private const val LINE_BREAK = "\r\n"

class WatchContentTest {
    @Test
    fun `the active alerts are first, each with the worst and the newest first`() {
        val content =
            listOf(
                named("Silenced", severity = "critical", state = AlertState.SILENCED),
                named("Slow", severity = "warning"),
                named("Old", severity = "critical", startedAt = NOW - Duration.ofHours(1)),
                named("New", severity = "critical"),
            ).forWatch()

        assertEquals(listOf("New", "Old", "Slow", "Silenced"), content.details?.run { alerts.map { it.name } })
        assertEquals(listOf(false, false, false, true), content.details?.run { alerts.map { it.isSilenced } })
        assertEquals(mapOf(AlertSeverity.CRITICAL to 2, AlertSeverity.WARNING to 1), content.counts)
    }

    @Test
    fun `an alert that nobody can act on is not on the watch`() {
        val states = AlertState.entries.map { named(it.name, severity = "critical", state = it) }

        val details = states.forWatch().details

        assertEquals(setOf("ACTIVE", "UNPROCESSED", "SILENCED"), details?.run { alerts.map { it.name }.toSet() })
        assertEquals(3, details?.total)
    }

    @Test
    fun `the watch gets the 50 most important alerts and the number of all`() {
        val minor = List(60) { named("Minor", severity = "info") }

        val details = (minor + named("Worst", severity = "critical")).forWatch().details

        assertEquals(50, details?.run { alerts.size })
        assertEquals("Worst", details?.run { alerts.first().name })
        assertEquals(61, details?.total)
    }

    @Test
    fun `the largest item fits into the Data Layer in each language`() {
        listOf("\u6F22", "\"", "\uD83D\uDC09", "\u0001a", "\\").forEach { text ->
            val long = text.repeat(5_000)
            val places = listOf("instance", "host", "service", "job", "namespace", "pod")
            val labels = (places + "alertname").associateWith { long }
            val content = List(100) { alert(labels = labels, summary = long) }.forWatch()

            val item = SAMPLE_WATCH_ALERTS.copy(reading = Reading(Dated(content, NOW)))

            val size = item.toBytes().size
            assertTrue("$text needs $size bytes", size < DATA_LAYER_LIMIT)
        }
    }

    @Test
    fun `an address goes with all of its scheme`() {
        assertEquals("See … now", "See svn+ssh://server.lab/x now".cutTo(length = 100))
    }

    @Test
    fun `a text is cut to one line and never in the middle of an emoji`() {
        assertEquals("disk full", " disk${LINE_BREAK}full$LINE_BREAK".cutTo(length = 9))
        assertEquals("disk f…", "disk full".cutTo(length = 7))
        assertEquals("C1 control", "disk full", "disk\u0085full".cutTo(length = 9))
        assertEquals("ab…", "ab\uD83D\uDC09cd".cutTo(length = 4))
        assertEquals("a\uD83D\uDC09…", "a\uD83D\uDC09bcd".cutTo(length = 4))
    }

    @Test
    fun `only four labels that say where the problem is leave the phone, and no address`() {
        val labels =
            mapOf(
                "token" to "secret",
                "job" to "node",
                "instance" to "https://grafana.example.org",
                "host" to "",
                "service" to "db",
                "pod" to "db-1",
                "device" to "sda",
                "namespace" to "storage",
            )

        val sent = alert(labels = labels).forWatch().labels

        val expected = listOf("service" to "db", "job" to "node", "namespace" to "storage", "pod" to "db-1")
        assertEquals(expected, sent.toList())
        assertFalse("example.org" in listOf(alert(labels = labels)).forWatch().toString())
    }

    @Test
    fun `an address in a text does not leave the phone`() {
        val labels = mapOf("alertname" to "See http://10.0.0.1:9090")
        val summary = "Look at https://grafana.example.org/d/1 (disk full)"

        val sent = alert(labels = labels, summary = summary).forWatch()

        assertEquals("See …", sent.name)
        assertEquals("Look at … (disk full)", sent.summary)
    }

    @Test
    fun `an item knows when it becomes stale`() {
        val problem = ReadProblem.UNREACHABLE
        val failed = SAMPLE_WATCH_ALERTS.run { copy(reading = reading.copy(problem = problem)) }

        assertEquals(NOW + Duration.ofMinutes(30), SAMPLE_WATCH_ALERTS.currentUntil)
        assertEquals(null, failed.currentUntil)
        assertEquals(null, SAMPLE_WATCH_ALERTS.copy(reading = Reading()).currentUntil)
    }
}
