package org.dr460nf1r3.dragoneye.core.query.rule

public data class RuleCounts(
    val firing: Int,
    val pending: Int,
    val inactive: Int,
    val recording: Int,
    val errors: Int,
)

public fun List<RuleGroup>.counts(): RuleCounts {
    val rules = flatMap { it.rules }
    val states = rules.filterIsInstance<Rule.Alerting>().groupingBy { it.state }.eachCount()
    return RuleCounts(
        firing = states[Rule.State.FIRING] ?: 0,
        pending = states[Rule.State.PENDING] ?: 0,
        inactive = states[Rule.State.INACTIVE] ?: 0,
        recording = rules.count { it is Rule.Recording },
        errors = rules.count { it.evaluation.health == Rule.Health.ERROR },
    )
}
