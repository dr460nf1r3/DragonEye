package org.dr460nf1r3.dragoneye.core.query.rule

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration

private val EVALUATION =
    Rule.Evaluation(health = Rule.Health.OK, lastError = null, duration = Duration.ZERO, lastAt = null)

/** The rule of the section "Alert states" of docs/specs/annotations.md. */
class ChartRulesTest {
    @Test
    fun `a rule belongs to a chart of the same metric`() {
        assertTrue(matches(rule = "up == 0", chart = "up"))
        assertTrue(matches(rule = "up == 0", chart = "sum(up) by (job)"))
        assertFalse(matches(rule = "up == 0", chart = "node_load1"))
    }

    @Test
    fun `two different values exclude each other`() {
        assertFalse(matches(rule = """up{job="a"}""", chart = """up{job="b"}"""))
        assertTrue(matches(rule = """up{job="a"}""", chart = """up{job="a"}"""))
        assertTrue(matches(rule = """up{job="a"}""", chart = """up{instance="b"}"""))
    }

    @Test
    fun `a value and its negation exclude each other, in both directions`() {
        assertFalse(matches(rule = """up{job="a"}""", chart = """up{job!="a"}"""))
        assertFalse(matches(rule = """up{job!="a"}""", chart = """up{job="a"}"""))
        assertTrue(matches(rule = """up{job="a"}""", chart = """up{job!="b"}"""))
    }

    @Test
    fun `a value and a pattern that it does not match exclude each other`() {
        assertFalse(matches(rule = """up{job="node"}""", chart = """up{job=~"no"}"""))
        assertFalse(matches(rule = """up{job=~"a|b"}""", chart = """up{job="node"}"""))
        assertTrue(matches(rule = """up{job="node"}""", chart = """up{job=~"no.*"}"""))
    }

    @Test
    fun `a value and the negation of a pattern that it matches exclude each other`() {
        assertFalse(matches(rule = """up{job="node"}""", chart = """up{job!~"no.*"}"""))
        assertTrue(matches(rule = """up{job="node"}""", chart = """up{job!~"no"}"""))
    }

    @Test
    fun `two patterns never exclude each other, although they have no value in common`() {
        assertTrue(matches(rule = """up{job=~"a"}""", chart = """up{job=~"b"}"""))
    }

    @Test
    fun `a pattern that the app cannot read excludes nothing`() {
        assertTrue(matches(rule = """up{job="a"}""", chart = """up{job=~"(?<name>a"}"""))
    }

    @Test
    fun `one selector in common is enough, also if it is only the divisor`() {
        assertTrue(matches(rule = "errors_total / requests_total > 0.1", chart = "rate(requests_total[5m])"))
        assertTrue(matches(rule = """up{job="b"} == 0""", chart = """up{job="a"} or up{job="b"}"""))
    }

    @Test
    fun `misses a rule without a metric and a rule with another metric for the same cause`() {
        assertFalse(matches(rule = "vector(1)", chart = "up"))
        assertFalse(matches(rule = """{__name__=~"up"} == 0""", chart = "up"))
        assertFalse(matches(rule = "probe_success == 0", chart = "up"))
    }

    @Test
    fun `follows a recording rule from the rule and from the chart`() {
        val recording = recording(name = "job:up:sum", expression = "sum by (job) (up)")

        assertTrue(matches(rule = "job:up:sum == 0", chart = "up", recording))
        assertTrue(matches(rule = "up == 0", chart = "job:up:sum", recording))
        assertTrue(matches(rule = "job:up:sum == 0", chart = "job:up:sum", recording))
    }

    @Test
    fun `a recording rule does not let an alert of another series through`() {
        val recording = recording(name = "job:up:sum", expression = "sum by (job) (up)")
        val rule = alerting("""job:up:sum{job="b"} == 0""")

        val found = ChartRules(listOf(recording, rule)).matching(listOf("""job:up:sum{job="a"}""")).single()

        assertFalse(found.isAbout(mapOf("job" to "b")))
        assertTrue(found.isAbout(mapOf("job" to "a")))
        assertTrue(found.isAbout(mapOf("severity" to "critical")))
    }

    @Test
    fun `each selector of the chart that uses the recording rule can permit an alert`() {
        val recording = recording(name = "job:up:sum", expression = """sum by (job) (up{team="ops"})""")
        val chart = """job:up:sum{job="a"} or job:up:sum{job="b"}"""

        val found = ChartRules(listOf(recording, alerting("up == 0"))).matching(listOf(chart)).single()

        assertTrue(found.isAbout(mapOf("job" to "b")))
        assertFalse(found.isAbout(mapOf("job" to "c")))
        assertFalse(found.isAbout(mapOf("job" to "a", "team" to "web")))
    }

    @Test
    fun `follows recording rules to a depth of five`() {
        val chain = Array(6) { recording(name = "level${it + 1}", expression = "level$it") }

        assertTrue(matches(rule = "level5 > 0", chart = "level0", *chain))
        assertFalse(matches(rule = "level6 > 0", chart = "level0", *chain))
    }

    @Test
    fun `stops at recording rules that use each other`() {
        assertFalse(
            matches(
                rule = "a > 0",
                chart = "up",
                recording(name = "a", expression = "b"),
                recording(name = "b", expression = "a"),
            ),
        )
    }

    @Test
    fun `an alert is dropped if one of its labels contradicts the chart`() {
        val rule = ruleOf(rule = "up == 0", chart = """up{instance="web-1",job=~"node|api"}""")

        assertTrue(rule.isAbout(mapOf("instance" to "web-1", "job" to "node")))
        assertFalse(rule.isAbout(mapOf("instance" to "web-2", "job" to "node")))
        assertFalse(rule.isAbout(mapOf("instance" to "web-1", "job" to "db")))
        assertTrue(rule.isAbout(mapOf("severity" to "critical")))
    }

    @Test
    fun `an alert stays if one of the matching selectors permits it`() {
        val rule = ruleOf(rule = "up == 0", chart = """up{job="a"} or up{job="b"} or down{job="c"}""")

        assertTrue(rule.isAbout(mapOf("job" to "b")))
        assertFalse(rule.isAbout(mapOf("job" to "c")))
    }

    private fun ruleOf(
        rule: String,
        chart: String,
    ) = ChartRules(listOf(alerting(rule))).matching(listOf(chart)).single()

    private fun matches(
        rule: String,
        chart: String,
        vararg others: Rule,
    ) = ChartRules(others.toList() + alerting(rule)).matching(listOf("other", chart)).isNotEmpty()

    private fun recording(
        name: String,
        expression: String,
    ) = Rule.Recording(name = name, expression = expression, labels = emptyMap(), evaluation = EVALUATION)

    private fun alerting(expression: String) =
        Rule.Alerting(
            name = "Sample",
            expression = expression,
            labels = emptyMap(),
            evaluation = EVALUATION,
            state = Rule.State.INACTIVE,
            pendingPeriod = Duration.ZERO,
            annotations = emptyMap(),
            alerts = emptyList(),
        )
}
