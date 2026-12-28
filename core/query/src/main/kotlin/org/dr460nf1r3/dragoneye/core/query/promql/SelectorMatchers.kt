package org.dr460nf1r3.dragoneye.core.query.promql

import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.textOfLiteral
import org.dr460nf1r3.dragoneye.core.lezer.SyntaxNode

private const val METRIC = "__name__"

/**
 * The matchers of all selectors of a PromQL query, for a search in the logs of the same things. The metric is left out,
 * and a label that must have two different values is too, because no line has both.
 * Ported from `packages/grafana-prometheus/src/language_utils.ts` of the Prometheus plugin 13.2.5 of Grafana
 * (AGPL-3.0-only).
 */
public fun labelMatchersIn(expression: String): List<LabelMatcher> {
    val matchers =
        PromqlGrammar
            .parse(numbersForVariables(expression))
            .preorder()
            .filter { it.name == NodeName.MATCHER }
            .mapNotNull { matcherOf(it, expression) }
            .filterNot { it.name == METRIC }
            .distinct()
            .toList()
    val fixed = matchers.filter { it.operation == LabelMatcher.Operation.EQUALS }.groupingBy { it.name }.eachCount()
    return matchers.filter { fixed.getOrDefault(it.name, 0) <= 1 }
}

private fun matcherOf(
    node: SyntaxNode,
    query: String,
): LabelMatcher? {
    val label = labelOf(node, query)
    val operation = LabelMatcher.Operation.entries.find { it.symbol == label?.operator }
    val value = node.child(NodeName.TEXT)?.let { textOfLiteral(it.textIn(query)) }
    return if (label == null || operation == null || value == null) null else LabelMatcher(label.name, value, operation)
}
