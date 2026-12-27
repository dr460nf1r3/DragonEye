package org.dr460nf1r3.dragoneye.core.query.promql

import org.dr460nf1r3.dragoneye.core.query.lezer.SyntaxNode

private val operators = mapOf("EqlSingle" to "=", "EqlRegex" to "=~", "Neq" to "!=", "NeqRegex" to "!~")

internal fun SyntaxNode.parent(name: String): SyntaxNode? = parent?.takeIf { it.name == name }

internal fun SyntaxNode.first(name: String): SyntaxNode? = children.firstOrNull()?.takeIf { it.name == name }

internal fun SyntaxNode.child(name: String): SyntaxNode? = children.firstOrNull { it.name == name }

internal fun SyntaxNode.textIn(query: String): String = query.substring(startIndex = start, endIndex = end)

private fun SyntaxNode.unquotedIn(query: String): String = textIn(query).drop(1).dropLast(1)

/**
 * The matchers of the braces that are complete.
 * Ported from `packages/grafana-prometheus/src/components/monaco-query-field/monaco-completion-provider/situation.ts`
 * of the plugin 13.2.5 of Grafana for Prometheus (AGPL-3.0-only).
 */
internal fun labelsIn(
    braces: SyntaxNode,
    query: String,
): List<Label> =
    listOf(NodeName.MATCHER, NodeName.QUOTED_MATCHER)
        .flatMap { kind -> braces.children.filter { it.name == kind } }
        .mapNotNull { labelOf(it, query) }

private fun labelOf(
    matcher: SyntaxNode,
    query: String,
): Label? {
    val name = matcher.first(NodeName.LABEL) ?: matcher.first(NodeName.QUOTED_LABEL)
    val operator = matcher.child("MatchOp")?.run { children.firstOrNull() }
    val value = matcher.children.lastOrNull()?.takeIf { it.name == NodeName.TEXT }
    val symbol = operators[operator?.name]
    return if (name == null || value == null || symbol == null) {
        null
    } else {
        Label(name = name.textIn(query), value = valueOf(value.textIn(query)), operator = symbol)
    }
}

// Only removes the escape of the quote, like the original. A text in backticks cannot have one.
private fun valueOf(literal: String): String {
    val quote = literal.first()
    return literal.drop(1).dropLast(1).replaceFirst(oldValue = "\\$quote", newValue = "$quote")
}

/**
 * The metric of the selector with these [braces]. A name with other characters than the usual ones is in the braces.
 */
internal fun metricOf(
    braces: SyntaxNode?,
    query: String,
): String? {
    val selector = braces?.parent(NodeName.SELECTOR)
    val quoted = selector?.first(NodeName.BRACES)?.first(NodeName.QUOTED_LABEL)?.first(NodeName.TEXT)
    return selector?.first(NodeName.IDENTIFIER)?.textIn(query) ?: quoted?.unquotedIn(query)
}

/** The first metric of a function or of an aggregation. */
internal fun metricIn(
    body: SyntaxNode,
    query: String,
): String? {
    val nodes = body.preorder()
    val name = nodes.firstOrNull { it.name == NodeName.IDENTIFIER }
    val quoted = nodes.firstOrNull { it.name == NodeName.TEXT }?.takeIf { it.parent(NodeName.QUOTED_LABEL) != null }
    return name?.textIn(query) ?: quoted?.unquotedIn(query)
}
