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
 * complete query, for example because it has a variable.
 */
public fun hasLineContent(query: String): Boolean {
    val tree = LogqlGrammar.parse(query)
    return resultOf(tree) != QueryResult.NUMBERS ||
        tree
            .preorder()
            .filter { it.name == LogqlNodes.STAGE }
            .any { stage -> stage.children.any { it.name !in STAGES_WITHOUT_CONTENT } }
}
