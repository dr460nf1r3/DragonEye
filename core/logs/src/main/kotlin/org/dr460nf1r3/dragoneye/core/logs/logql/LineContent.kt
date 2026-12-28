package org.dr460nf1r3.dragoneye.core.logs.logql

// A stage that a later version of Loki adds is not in this list, so its labels count as content.
private val STAGES_WITHOUT_CONTENT =
    setOf(
        "Pipe",
        "LineFilters",
        LogqlNodes.LABEL_FILTER,
        "LineFormatExpr",
        "DecolorizeExpr",
        "DropLabelsExpr",
        "KeepLabelsExpr",
    )

/**
 * Whether the answer of a query can have a part of a log line, as a line or in a label. Also true if the text is not a
 * complete query, for example because it has a variable. Loki itself replaces a macro for the range, such as `$__auto`.
 */
public fun hasLineContent(query: String): Boolean {
    val nodes = LogqlGrammar.parse(query).preorder().toList()
    return nodes.none { it.name == "MetricExpr" } ||
        nodes.any { node ->
            when {
                node.isError -> node.parent("Range") == null
                node.name == LogqlNodes.STAGE -> node.children.any { it.name !in STAGES_WITHOUT_CONTENT }
                else -> false
            }
        }
}
