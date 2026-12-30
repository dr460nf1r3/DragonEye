package org.dr460nf1r3.dragoneye.core.logs.logql

import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.lezer.SyntaxNode

private const val AGGREGATION = "VectorAggregationExpr"
private const val CALCULATION = "MetricExpr"
private const val PIPE = '|'
private const val STARTS = "({,"
private val ITEM_PARENTS = setOf(LogqlNodes.SELECTOR, "Matchers", "Grouping", "Labels")
private val word = Regex("[A-Za-z0-9_:$]*$")

/** Null if nothing fits at the [cursor], which is the number of characters before it. */
public fun placeIn(
    query: String,
    cursor: Int,
): LogqlPlace? {
    val before = query.take(cursor)
    val literal = openLiteral(before)
    val typed = word.find(before)?.value.orEmpty()
    val start = literal ?: before.removeSuffix(typed).length
    return when {
        query.isBlank() -> {
            LogqlPlace.Empty
        }

        literal != null && query[literal] == COMMENT -> {
            null
        }

        else -> {
            LogqlPlaces(
                query = query,
                before = before.take(start),
                cursor = cursor,
                isInLiteral = literal != null,
            ).find()
        }
    }
}

/**
 * The parser stops at the end of the text [before] the word that the user writes. The error that it leaves there is in
 * the node that is not complete, so it tells what comes next, also if the rest of the query has errors.
 */
private class LogqlPlaces(
    private val query: String,
    private val before: String,
    private val cursor: Int,
    private val isInLiteral: Boolean,
) {
    private val tree = LogqlGrammar.parse(before)
    private val missing = tree.preorder().firstOrNull { it.isError && it.start == before.length }
    private val whole by lazy { LogqlGrammar.parse(query) }

    // The pipe can still become a part of `|=`.
    private val isAtPipe = before.length == cursor && before.endsWith(PIPE)

    // Each item of a list needs a bracket or a comma before it.
    private val isAtStart = before.trimEnd().lastOrNull().let { it == null || it in STARTS }

    fun find(): LogqlPlace? {
        val parent = missing?.parent
        return when {
            isInLiteral -> parent?.let(::valueOf)
            missing == null -> afterStage(isInFunction = false).takeIf { resultOf(tree) == QueryResult.LINES }
            parent == null || parent.name == tree.name -> LogqlPlace.Calculation
            parent.name in ITEM_PARENTS -> if (isAtStart) itemOf(parent) else null
            else -> inExpression(parent)
        }
    }

    private fun itemOf(parent: SyntaxNode): LogqlPlace =
        if (parent.isIn(LogqlNodes.SELECTOR)) {
            LogqlPlace.LabelNames(othersIn(parent))
        } else {
            LogqlPlace.Grouping(countedBy(parent))
        }

    private fun inExpression(parent: SyntaxNode): LogqlPlace? =
        when (parent.name) {
            LogqlNodes.MATCHER -> {
                valueOf(parent)
            }

            "Range" -> {
                LogqlPlace.Range
            }

            LogqlNodes.STAGE -> {
                stageOf(isInFunction = parent.isIn(CALCULATION))
            }

            "LogRangeExpr" -> {
                if (parent.child("Range") == null) afterStage(isInFunction = true) else null
            }

            "RangeAggregationExpr" -> {
                LogqlPlace.Stream.takeIf { isAtStart && parent.child("LogRangeExpr") == null }
            }

            "BinOpExpr", "BinOpModifier", "LogExpr" -> {
                LogqlPlace.Calculation
            }

            AGGREGATION, "LabelReplaceExpr" -> {
                LogqlPlace.Calculation.takeIf { isAtStart && parent.child(CALCULATION) == null }
            }

            else -> {
                null
            }
        }

    private fun stageOf(isInFunction: Boolean) =
        if (isAtPipe) afterStage(isInFunction) else LogqlPlace.AfterPipe(isInFunction)

    // A list directly behind the last bracket would cover the text that the user still reads.
    private fun afterStage(isInFunction: Boolean): LogqlPlace? {
        val start = if (isAtPipe) before.lastIndex else before.length
        val isApart = start < before.length || before.last().isWhitespace()
        return if (isApart) LogqlPlace.AfterStage(start, isInFunction) else null
    }

    // The labels of a filter behind the pipe can come from the line, and Loki has no list of these.
    private fun valueOf(matcher: SyntaxNode): LogqlPlace? {
        val label = matcher.first("Identifier")?.textIn(before)
        val hasOperator = matcher.children.size > 2
        return if (label == null || !hasOperator || !matcher.isIn(LogqlNodes.SELECTOR)) {
            null
        } else {
            LogqlPlace.LabelValues(label = label, others = othersIn(matcher), literal = literal())
        }
    }

    private fun literal(): IntRange? {
        if (!isInLiteral) return null
        val end = literalEnd(query, before.length) ?: cursor
        return before.length until end
    }

    private fun othersIn(node: SyntaxNode): List<LabelMatcher> {
        val selector = node.around(LogqlNodes.SELECTOR) ?: return emptyList()
        return matchersOf(wholeNode(selector)).filterNot { cursor in it.start..it.end }.readable()
    }

    private fun countedBy(grouping: SyntaxNode): List<LabelMatcher> {
        val counted =
            grouping
                .around(AGGREGATION)
                ?.let(::wholeNode)
                ?.preorder()
                .orEmpty()
        return matchersOf(counted.find { it.name == LogqlNodes.SELECTOR }).readable()
    }

    private fun wholeNode(part: SyntaxNode): SyntaxNode? =
        whole.preorder().find { it.name == part.name && it.start == part.start }

    private fun Sequence<SyntaxNode>.readable() = mapNotNull { matcherOf(it, query) }.toList()
}

private fun matchersOf(selector: SyntaxNode?): Sequence<SyntaxNode> =
    selector?.preorder().orEmpty().filter { it.name == LogqlNodes.MATCHER }

private fun SyntaxNode.isIn(name: String) = around(name) != null

private fun SyntaxNode.around(name: String): SyntaxNode? = generateSequence(this) { it.parent }.find { it.name == name }
