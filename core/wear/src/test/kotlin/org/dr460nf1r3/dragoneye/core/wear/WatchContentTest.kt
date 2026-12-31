package org.dr460nf1r3.dragoneye.core.wear

import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.model.Dated
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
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
            ).forWatch(OwnHosts())

        assertEquals(listOf("New", "Old", "Slow", "Silenced"), content.details?.run { alerts.map { it.name } })
        assertEquals(listOf(false, false, false, true), content.details?.run { alerts.map { it.isSilenced } })
        assertEquals(mapOf(AlertSeverity.CRITICAL to 2, AlertSeverity.WARNING to 1), content.counts)
    }

    @Test
    fun `a suppressed alert is not in the list, but the watch knows that it exists`() {
        val alerts =
            AlertState.entries.map { state ->
                named(state.name, severity = "critical", state = state).copy(fingerprint = idOf(state.ordinal))
            }

        val content = alerts.forWatch(OwnHosts())
        val details = content.details

        assertEquals(setOf("ACTIVE", "UNPROCESSED", "SILENCED"), details?.run { this.alerts.map { it.name }.toSet() })
        assertEquals(3, details?.total)
        assertEquals(listOf(AlertState.INHIBITED, AlertState.MUTED).map { idOf(it.ordinal) }, details?.suppressed)
        assertEquals(2, content.suppressed)
    }

    @Test
    fun `an alert ends for the watch only if the server does not have it any more`() {
        val target = PhoneTarget(HOME.id, DISK)

        fun stateFor(alerts: List<Alert>) =
            PhoneData
                .Alerts(listOf(SAMPLE_WATCH_ALERTS.copy(reading = Reading(Dated(alerts.forWatch(OwnHosts()), NOW)))))
                .stateWithout(target, NOW)

        listOf(AlertState.INHIBITED, AlertState.MUTED).forEach { state ->
            assertEquals(WatchState.Suppressed, stateFor(listOf(alert(state = state))))
        }
        assertEquals(WatchState.Over, stateFor(emptyList()))
        val storm = List(5_000) { alert(idOf(it + 1_000), state = AlertState.INHIBITED) }
        assertEquals(WatchState.Suppressed, stateFor(storm + alert(state = AlertState.INHIBITED)))
    }

    @Test
    fun `the watch gets the 50 most important alerts and the number of all`() {
        val minor = List(60) { named("Minor", severity = "info") }

        val details = (minor + named("Worst", severity = "critical")).forWatch(OwnHosts()).details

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
            val shown = List(100) { alert(labels = labels, summary = long) }
            val storm = List(5_000) { alert(idOf(it), state = AlertState.INHIBITED) }
            val content = (shown + storm).forWatch(OwnHosts())

            val item = SAMPLE_WATCH_ALERTS.copy(reading = Reading(Dated(content, NOW)))

            val size = item.toBytes().size
            assertTrue("$text needs $size bytes", size < DATA_LAYER_LIMIT)
            val known = content.details?.run { suppressed.size } ?: 0
            assertTrue("$text leaves space for $known suppressed alerts", known >= 500)
        }
    }

    private fun idOf(number: Int) = Fingerprint("%016x".format(number))

    @Test
    fun `an address goes with all of its scheme`() {
        assertEquals("See … now", "See svn+ssh://server.lab/x now".cutTo(length = 100, OwnHosts()))
    }

    @Test
    fun `a text is cut to one line and never in the middle of an emoji`() {
        assertEquals("disk full", " disk${LINE_BREAK}full$LINE_BREAK".cutTo(length = 9, OwnHosts()))
        assertEquals("disk f…", "disk full".cutTo(length = 7, OwnHosts()))
        assertEquals("C1 control", "disk full", "disk\u0085full".cutTo(length = 9, OwnHosts()))
        assertEquals("ab…", "ab\uD83D\uDC09cd".cutTo(length = 4, OwnHosts()))
        assertEquals("a\uD83D\uDC09…", "a\uD83D\uDC09bcd".cutTo(length = 4, OwnHosts()))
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

        val sent = alert(labels = labels).forWatch(OwnHosts()).labels

        val expected = listOf("service" to "db", "job" to "node", "namespace" to "storage", "pod" to "db-1")
        assertEquals(expected, sent.toList())
        assertFalse("example.org" in listOf(alert(labels = labels)).forWatch(OwnHosts()).toString())
    }

    @Test
    fun `an address in a text does not leave the phone`() {
        val labels = mapOf("alertname" to "See http://10.0.0.1:9090")
        val summary = "Look at https://grafana.example.org/d/1 (disk full)"

        val sent = alert(labels = labels, summary = summary).forWatch(OwnHosts())

        assertEquals("See …", sent.name)
        assertEquals("Look at … (disk full)", sent.summary)
    }

    @Test
    fun `an address of the profile without a scheme does not leave the phone`() {
        val hosts = HOME.copy(relayUrl = "https://Relay.example.org:8443/x").hosts
        val labels =
            mapOf(
                "alertname" to "GRAFANA.example.org is slow",
                "instance" to "Grafana.Example.org:443",
                "host" to "relay.example.org",
                "service" to "auth.example.org",
                "pod" to "xgrafana.example.org",
            )
        val summary = "See grafana.example.org:443/d/1, then relay.example.org."

        val sent = alert(labels = labels, summary = summary).forWatch(hosts)

        assertEquals("… is slow", sent.name)
        assertEquals("See … then …", sent.summary)
        assertEquals("the pod is another host", mapOf("pod" to "xgrafana.example.org"), sent.labels)
    }

    @Test
    fun `an IP address is not a part of another one`() {
        val hosts = HOME.copy(grafanaUrl = "http://10.0.0.1:3000", login = LoginMethod.Password).hosts

        val sent = alert(labels = mapOf("instance" to "10.0.0.12:9100", "host" to "10.0.0.1")).forWatch(hosts)

        assertEquals(mapOf("instance" to "10.0.0.12:9100"), sent.labels)
    }

    /** A server in the network at home often has the name of its program. */
    @Test
    fun `a host of one word only counts with its port or as a whole label`() {
        val hosts = HOME.copy(grafanaUrl = "http://grafana:3000", login = LoginMethod.Password).hosts
        val labels = mapOf("instance" to "grafana:3000", "host" to "grafana", "service" to "grafana-agent")

        val sent = alert(labels = labels, summary = "Grafana at grafana:3000 is slow").forWatch(hosts)

        assertEquals("Grafana at … is slow", sent.summary)
        assertEquals(mapOf("service" to "grafana-agent"), sent.labels)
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
