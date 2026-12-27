package org.dr460nf1r3.dragoneye.core.query.rule

/** Accepts a rule that passes each part. An empty part accepts all rules. */
public data class RuleFilter(
    /** A recording rule has no state, so it does not pass if there is one. */
    val states: Set<Rule.State> = emptySet(),
    /** The result of the last evaluation. */
    val health: Set<Rule.Health> = emptySet(),
    /** A part of the name, of the expression or of a label. */
    val search: String = "",
)

public fun RuleFilter.accepts(rule: Rule): Boolean =
    (states.isEmpty() || (rule as? Rule.Alerting)?.state in states) &&
        (health.isEmpty() || rule.evaluation.health in health) &&
        texts(rule).any { it.contains(search.trim(), ignoreCase = true) }

private fun texts(rule: Rule): List<String> =
    listOf(rule.name, rule.expression) + rule.labels.map { (name, value) -> "$name=$value" }

/** The groups with the rules that pass. A group without one is left out. */
public fun List<RuleGroup>.filter(filter: RuleFilter): List<RuleGroup> =
    map { group -> group.copy(rules = group.rules.filter(filter::accepts)) }.filter { it.rules.isNotEmpty() }
