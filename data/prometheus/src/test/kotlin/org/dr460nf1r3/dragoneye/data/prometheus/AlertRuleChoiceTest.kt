package org.dr460nf1r3.dragoneye.data.prometheus

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.query.rule.ChartRules
import org.dr460nf1r3.dragoneye.core.query.rule.Rule
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.Instant
import kotlin.time.Duration.Companion.ZERO

private val PANEL = PanelKey("1")
private val START = Instant.parse("2026-12-25T10:00:00Z")
private val NOW = JsonArray(listOf(JsonPrimitive(START.epochSecond + 60), JsonPrimitive("1")))
private val STEPS =
    AlertSteps(
        first = START,
        last = START.plusSeconds(60),
        step = Duration.ofSeconds(15),
        until = START.plusSeconds(60),
    )

private val CHART = listOf("""up{instance="a"}""", """node_load1{instance="b"}""")

/** More than one rule can have the name of an alert. */
class AlertRuleChoiceTest {
    private val general = rule("up < 1", emptyMap())
    private val critical = rule("up == 0", mapOf("severity" to "critical"))

    @Test
    fun `an alert belongs only to the rule with the most fixed labels`() {
        assertEquals(listOf("up == 0"), expressionsOf(listOf(general, critical), "severity" to "critical"))
        assertEquals(listOf("up == 0"), expressionsOf(listOf(critical, general), "severity" to "critical"))
        assertEquals(listOf("up < 1"), expressionsOf(listOf(critical, general), "severity" to "info"))
    }

    @Test
    fun `an alert of two equal rules is there one time`() {
        val other = rule("up != 1", emptyMap())

        assertEquals(1, expressionsOf(listOf(general, other), "severity" to "info").size)
    }

    @Test
    fun `a rule that is not about the chart does not take an alert away from it`() {
        val elsewhere = rule("node_load1 > 9", mapOf("severity" to "critical"))

        assertEquals(listOf("up < 1"), expressionsOf(listOf(elsewhere, general), "severity" to "critical"))
    }

    private fun expressionsOf(
        rules: List<Rule.Alerting>,
        vararg labels: Pair<String, String>,
    ): List<String> {
        val metric = mapOf("alertname" to "Down", "instance" to "a", "alertstate" to "firing") + labels
        val series =
            AlertSeries(STEPS, AlertSeries.Answer(WireMatrix(emptyList()), WireMatrix(emptyList())), firing = null)
        val active = ActiveAlerts(WireVector(listOf(WireVector.Sample(metric, NOW))))
        val history = AlertHistory(active, rules.associateWith { series })
        val states = history.statesFor(mapOf(PANEL to ChartRules(rules).matching(CHART)))
        return states.byPanel[PANEL].orEmpty().map { it.expression }
    }

    private fun rule(
        expression: String,
        labels: Map<String, String>,
    ) = Rule.Alerting(
        name = "Down",
        expression = expression,
        labels = labels,
        evaluation = Rule.Evaluation(health = Rule.Health.OK, lastError = null, duration = ZERO, lastAt = null),
        state = Rule.State.FIRING,
        pendingPeriod = ZERO,
        annotations = emptyMap(),
        alerts = emptyList(),
    )
}
