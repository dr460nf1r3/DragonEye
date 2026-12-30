package org.dr460nf1r3.dragoneye.core.logs.logql

/** What Loki answers to a LogQL query. */
public enum class QueryResult { LINES, NUMBERS, UNKNOWN }

/** `UNKNOWN` if the text has an error, because Loki decides about such a text. */
public fun resultOf(query: String): QueryResult {
    val tree = LogqlGrammar.parse(query)
    val expression = tree.first("Expr")
    val kinds = expression?.run { children.map { it.name } }.orEmpty()
    return when {
        tree.preorder().any { it.isError } -> QueryResult.UNKNOWN
        "MetricExpr" in kinds -> QueryResult.NUMBERS
        "LogExpr" in kinds -> QueryResult.LINES
        else -> QueryResult.UNKNOWN
    }
}
