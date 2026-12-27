package org.dr460nf1r3.dragoneye.core.query.console

import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.query.rule.alertingRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class ServiceLinksTest {
    @Test
    fun `an alert opens the expression of its rule`() {
        val url = "https://prometheus.example.org/graph?g0.expr=sum%28up%7Bjob%3D%22a%2Bb%22%7D%29+%3D%3D+0&g0.tab=1"

        assertEquals(ConsoleQuery("""sum(up{job="a+b"}) == 0"""), alert(url).consoleQuery())
    }

    @Test
    fun `an alert of another program has no expression`() {
        listOf(null, "", "https://grafana.example.org/a/1", "http://p/graph?g0.expr=%zz", "http://p/graph?g0.expr=")
            .forEach { assertNull(it, alert(it).consoleQuery()) }
    }

    /** The label `instance` of the alert has another value than the template of the rule. */
    @Test
    fun `a rule finds its alerts by its name and its fixed labels`() {
        val labels = mapOf("severity" to "critical", "instance" to "{{ \$labels.instance }}")
        val rule = alertingRule("TargetDown", labels = labels)

        assertEquals(listOf("alertname=\"TargetDown\"", "severity=\"critical\""), rule.alertMatchers().map { "$it" })
        assertEquals("up == 0", rule.consoleQuery().expression)
    }

    /** The back stack is saved with this format, and an update of the app reads it again. */
    @Test
    fun `a link stays the same after the system restarts the app`() {
        val query = ConsoleQuery("up", ConsoleQuery.Mode.GRAPH)

        assertEquals(query, Json.decodeFromString<ConsoleQuery>(Json.encodeToString(query)))
    }

    private fun alert(generatorUrl: String?) =
        Alert(
            fingerprint = Fingerprint("1"),
            labels = emptyMap(),
            annotations = emptyMap(),
            state = AlertState.ACTIVE,
            receivers = emptyList(),
            startedAt = Instant.EPOCH,
            silencedBy = emptyList(),
            generatorUrl = generatorUrl,
        )
}
