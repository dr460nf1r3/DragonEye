package org.dr460nf1r3.dragoneye.core.query.rule

/** The number of the rules. The maps have each state and each health, also with the number zero. */
public data class RuleCounts(
    val states: Map<Rule.State, Int>,
    val health: Map<Rule.Health, Int>,
    val recording: Int,
) {
    public val alerting: Int get() = states.values.sum()
}

public fun List<RuleGroup>.counts(): RuleCounts {
    val rules = flatMap { it.rules }
    val alerting = rules.filterIsInstance<Rule.Alerting>()
    return RuleCounts(
        states = Rule.State.entries.associateWith { state -> alerting.count { it.state == state } },
        health = Rule.Health.entries.associateWith { health -> rules.count { it.evaluation.health == health } },
        recording = rules.size - alerting.size,
    )
}
