package org.dr460nf1r3.dragoneye.core.query.filter

import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter.Operator
import org.dr460nf1r3.dragoneye.core.query.completion.escaped
import org.dr460nf1r3.dragoneye.core.query.completion.isPlainName
import org.dr460nf1r3.dragoneye.core.query.lezer.SyntaxNode
import org.dr460nf1r3.dragoneye.core.query.promql.NodeName
import org.dr460nf1r3.dragoneye.core.query.promql.child
import org.dr460nf1r3.dragoneye.core.query.promql.textIn

private const val QUOTE = "\""
private val PATTERN_SIGN = Regex("""[\\^$*+?.()|\[\]{}]""")
private val MATCHERS = setOf(NodeName.MATCHER, NodeName.QUOTED_MATCHER)

/** The label is with its quotes if it needs some. A metric name in the braces is a [label] without a value. */
internal data class Matcher(
    val label: String,
    val operator: String = "",
    val value: String = "",
)

internal fun Matcher.isLike(other: Matcher): Boolean =
    label.removeSurrounding(QUOTE) == other.label.removeSurrounding(QUOTE) && value == other.value

internal fun matcherOf(
    node: SyntaxNode,
    query: String,
): Matcher? {
    val operator = node.child("MatchOp")
    val value = node.children.lastOrNull()
    return if (node.name !in MATCHERS || operator == null || value == null) {
        null
    } else {
        Matcher(
            label = node.children.first().textIn(query),
            operator = operator.textIn(query),
            value = value.textIn(query),
        )
    }
}

internal fun matcherOf(filter: LabelFilter): Matcher {
    val operator =
        when (filter.operator) {
            Operator.ONE_OF -> Operator.MATCHES

            Operator.NONE_OF -> Operator.NOT_MATCHES

            Operator.EQUAL,
            Operator.NOT_EQUAL,
            Operator.MATCHES,
            Operator.NOT_MATCHES,
            Operator.LESS,
            Operator.LESS_OR_EQUAL,
            Operator.GREATER,
            Operator.GREATER_OR_EQUAL,
            -> filter.operator
        }
    val value =
        if (filter.operator.hasManyValues) {
            filter.values.joinToString("|") { PATTERN_SIGN.replace(it) { sign -> "\\${sign.value}" } }
        } else {
            filter.values.firstOrNull().orEmpty()
        }
    val label = if (isPlainName(filter.label)) filter.label else quoted(filter.label)
    return Matcher(label = label, operator = operator.sign, value = quoted(value))
}

private fun quoted(text: String) = QUOTE + escaped(text) + QUOTE
