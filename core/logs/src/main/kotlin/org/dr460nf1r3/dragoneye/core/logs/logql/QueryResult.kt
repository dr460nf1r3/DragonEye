package org.dr460nf1r3.dragoneye.core.logs.logql

import org.dr460nf1r3.dragoneye.core.lezer.SyntaxNode

/** What Loki gives for a query. */
public enum class QueryResult {
    LINES,
    NUMBERS,

    /** The text is not a complete query, so only Loki can say what is wrong. */
    UNKNOWN,
}

/** Loki itself replaces a macro for the range, such as `$__auto`, so it is not an error. */
public fun resultOf(query: String): QueryResult = resultOf(LogqlGrammar.parse(query))

internal fun resultOf(tree: SyntaxNode): QueryResult {
    val nodes = tree.preorder().toList()
    return when {
        nodes.any { it.isError && it.parent("Range") == null } -> QueryResult.UNKNOWN
        nodes.any { it.name == "MetricExpr" } -> QueryResult.NUMBERS
        else -> QueryResult.LINES
    }
}
