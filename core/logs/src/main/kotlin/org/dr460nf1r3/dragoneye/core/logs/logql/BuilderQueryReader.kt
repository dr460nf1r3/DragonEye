package org.dr460nf1r3.dragoneye.core.logs.logql

import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.textOfLiteral
import org.dr460nf1r3.dragoneye.core.lezer.SyntaxNode

/** Goes through the tree of a text, and stops at the first node that a [BuilderQuery] has no place for. */
internal class BuilderQueryReader(
    private val text: String,
) {
    fun read(): BuilderQuery? =
        if (text.isBlank()) BuilderQuery() else partsIn(LogqlGrammar.parse(text))?.fold(BuilderQuery(), ::added)

    private fun added(
        query: BuilderQuery,
        part: Part,
    ): BuilderQuery =
        when (part) {
            is Part.Selector -> query.copy(matchers = query.matchers + part.matcher)
            is Part.Line -> query.copy(lineFilters = query.lineFilters + part.filter)
            is Part.Label -> query.copy(labelFilters = query.labelFilters + part.filter)
        }

    private fun partsIn(node: SyntaxNode): List<Part>? =
        when {
            node.name in WRAPPERS -> {
                node.children
                    .map(::partsIn)
                    .allOrNull()
                    ?.flatten()
            }

            node.name == "Pipe" || node.isMissingMatcher(text) -> {
                emptyList()
            }

            node.name == LogqlNodes.MATCHER -> {
                matcherOf(node, text)?.let { listOf(Part.Selector(it)) }
            }

            node.name == LogqlNodes.LABEL_FILTER -> {
                onlyMatcherIn(node, text)?.let { listOf(Part.Label(it)) }
            }

            node.name == "LineFilter" -> {
                lineFilterOf(node)
            }

            else -> {
                null
            }
        }

    private fun lineFilterOf(node: SyntaxNode): List<Part>? {
        val symbol = node.first("Filter")?.textIn(text)
        val operation = LineFilter.Operation.entries.find { it.symbol == symbol }
        val literal =
            node.children
                .drop(1)
                .singleOrNull()
                ?.takeIf { it.name == LogqlNodes.TEXT }
        val value = literal?.let { textOfLiteral(it.textIn(text)) }
        return if (operation == null || value == null) null else listOf(Part.Line(LineFilter(value, operation)))
    }

    private fun <T : Any> List<T?>.allOrNull(): List<T>? = filterNotNull().takeIf { it.size == size }

    private sealed interface Part {
        data class Selector(
            val matcher: LabelMatcher,
        ) : Part

        data class Line(
            val filter: LineFilter,
        ) : Part

        data class Label(
            val filter: LabelMatcher,
        ) : Part
    }

    private companion object {
        val WRAPPERS =
            setOf(
                "LogQL",
                "Expr",
                "LogExpr",
                LogqlNodes.SELECTOR,
                "Matchers",
                "PipelineExpr",
                LogqlNodes.STAGE,
                "LineFilters",
            )
    }
}
