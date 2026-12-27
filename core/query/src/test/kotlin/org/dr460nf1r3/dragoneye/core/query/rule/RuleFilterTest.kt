package org.dr460nf1r3.dragoneye.core.query.rule

import org.junit.Assert.assertEquals
import org.junit.Test

class RuleFilterTest {
    private val firing = alertingRule("TargetDown", Rule.State.FIRING, labels = mapOf("severity" to "critical"))
    private val pending = alertingRule("DiskFull", Rule.State.PENDING, error = "many-to-many matching")
    private val inactive = alertingRule("Quiet")
    private val recording = recordingRule("job:up:sum", error = "bad")
    private val groups = listOf(group("one", firing, recording), group("two", pending, inactive))

    @Test
    fun `an empty filter accepts all rules`() {
        assertEquals(listOf(firing, recording, pending, inactive), found(RuleFilter()))
    }

    @Test
    fun `a state only accepts alerting rules`() {
        assertEquals(listOf(firing), found(RuleFilter(states = setOf(Rule.State.FIRING))))
    }

    @Test
    fun `finds the rules with errors`() {
        assertEquals(listOf(recording, pending), found(RuleFilter(health = setOf(Rule.Health.ERROR))))
        assertEquals(listOf(pending), found(RuleFilter(setOf(Rule.State.PENDING), health = setOf(Rule.Health.ERROR))))
    }

    @Test
    fun `searches the name, the expression and the labels`() {
        assertEquals(listOf(firing), found(RuleFilter(search = " targetdown ")))
        assertEquals(listOf(recording), found(RuleFilter(search = "SUM(up)")))
        assertEquals(listOf(firing), found(RuleFilter(search = "severity=crit")))
        assertEquals(emptyList<Rule>(), found(RuleFilter(search = "nothing")))
    }

    @Test
    fun `counts the rules by state and by the health of all rules`() {
        val new = inactive.copy(evaluation = inactive.evaluation.copy(health = Rule.Health.UNKNOWN))
        val counts = (groups + group("three", new)).counts()

        assertEquals(
            listOf(2, 1, 1),
            listOf(Rule.State.INACTIVE, Rule.State.PENDING, Rule.State.FIRING).map(counts.states::getValue),
        )
        assertEquals(
            listOf(2, 2, 1),
            listOf(Rule.Health.OK, Rule.Health.ERROR, Rule.Health.UNKNOWN).map(counts.health::getValue),
        )
        assertEquals(4 to 1, counts.alerting to counts.recording)
    }

    private fun found(filter: RuleFilter) = groups.flatMap { it.rules }.filter(filter::accepts)
}
