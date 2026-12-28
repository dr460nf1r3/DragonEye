package org.dr460nf1r3.dragoneye.core.query.promql

import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.matches
import org.dr460nf1r3.dragoneye.core.query.lezer.SyntaxNode

private const val METRIC_LABEL = "__name__"
private const val RAW_QUOTE = '`'
private val ESCAPE = Regex("""\\(.)""")

/** A metric name with its label matchers. */
internal data class SeriesSelector(
    val metric: String,
    val matchers: List<LabelMatcher>,
)

/** False if a label has matchers that exclude each other. The app does not compare two patterns. */
internal fun SeriesSelector.canMeet(other: SeriesSelector): Boolean =
    metric == other.metric && !contradicts(other.fixedLabels()) && !other.contradicts(fixedLabels())

/** True if one of the [labels] has a value that a matcher refuses. A label that is not in it contradicts nothing. */
internal fun SeriesSelector.contradicts(labels: Map<String, String>): Boolean =
    matchers.any { it.name in labels && it.isValid && !it.matches(labels) }

private fun SeriesSelector.fixedLabels() =
    matchers.filter { it.operation == LabelMatcher.Operation.EQUALS }.associate { it.name to it.value }

/** The selectors with a metric name. A selector with only a pattern for the name is not there. */
internal fun selectorsIn(expression: String): List<SeriesSelector> {
    val query = numbersForVariables(expression)
    return PromqlGrammar
        .parse(query)
        .preorder()
        .filter { it.name == NodeName.SELECTOR }
        .mapNotNull { selectorOf(it, query) }
        .toList()
}

private fun selectorOf(
    selector: SyntaxNode,
    query: String,
): SeriesSelector? {
    val braces = selector.child(NodeName.BRACES)
    val matchers = braces?.let { matchersIn(it, query) }.orEmpty()
    val named = matchers.find { it.name == METRIC_LABEL && it.operation == LabelMatcher.Operation.EQUALS }?.value
    val name = selector.first(NodeName.IDENTIFIER)?.textIn(query) ?: metricOf(braces, query) ?: named
    return name?.let { metric ->
        SeriesSelector(metric = metric, matchers = matchers.filterNot { it.name == METRIC_LABEL })
    }
}

private fun matchersIn(
    braces: SyntaxNode,
    query: String,
): List<LabelMatcher> =
    braces.children.filter { it.name == NodeName.MATCHER || it.name == NodeName.QUOTED_MATCHER }.mapNotNull { node ->
        val name = node.children.first().textIn(query)
        val value = node.child(NodeName.TEXT)?.textIn(query)
        val symbol = node.child("MatchOp")?.textIn(query)
        val operation = LabelMatcher.Operation.entries.find { it.symbol == symbol }
        if (value == null || operation == null) {
            null
        } else {
            LabelMatcher(name = name.trim('"', '\'', RAW_QUOTE), value = valueOf(value), operation = operation)
        }
    }

// The server reads the escapes before it reads a pattern, so "1\\.2" is the pattern 1\.2.
private fun valueOf(literal: String): String {
    val inside = literal.drop(1).dropLast(1)
    if (literal.first() == RAW_QUOTE) return inside
    return inside.replace(ESCAPE) { escape ->
        when (val character = escape.groupValues.last()) {
            "n" -> "\n"
            "t" -> "\t"
            else -> character
        }
    }
}
