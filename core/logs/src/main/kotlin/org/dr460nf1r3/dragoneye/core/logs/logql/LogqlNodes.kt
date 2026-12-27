package org.dr460nf1r3.dragoneye.core.logs.logql

import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.textOfLiteral
import org.dr460nf1r3.dragoneye.core.lezer.SyntaxNode

/** The nodes of the grammar that more than one place needs. */
internal object LogqlNodes {
    const val LABEL_FILTER: String = "LabelFilter"
    const val MATCHER: String = "Matcher"
    const val SELECTOR: String = "Selector"
    const val STAGE: String = "PipelineStage"
    const val TEXT: String = "String"
}

/** Null if a string has an escape that Loki refuses. */
internal fun matcherOf(
    node: SyntaxNode,
    query: String,
): LabelMatcher? {
    val name = node.first("Identifier")?.textIn(query)
    val operator = node.children.getOrNull(1)?.textIn(query)
    val operation = LabelMatcher.Operation.entries.find { it.symbol == operator }
    val value = node.child(LogqlNodes.TEXT)?.let { textOfLiteral(it.textIn(query)) }
    return if (name == null || operation == null || value == null) null else LabelMatcher(name, value, operation)
}

/** The matcher of a filter after the pipe. Null if the filter compares numbers or has more than one condition. */
internal fun onlyMatcherIn(
    filter: SyntaxNode,
    query: String,
): LabelMatcher? =
    filter.children
        .singleOrNull()
        ?.takeIf { it.name == LogqlNodes.MATCHER }
        ?.let { matcherOf(it, query) }

/**
 * Whether this is the error in `{}`, which has no matcher yet. The user starts with it, so it is not wrong here. The
 * node of such a selector also has the space after it.
 */
internal fun SyntaxNode.isMissingMatcher(query: String): Boolean {
    val selector = parent(LogqlNodes.SELECTOR)?.textIn(query).orEmpty()
    return isError && selector.filterNot(Char::isWhitespace) == "{}"
}
