package org.dr460nf1r3.dragoneye.core.logs.logql

import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.lezer.SyntaxNode

/**
 * Changes the filters of a query and keeps the rest of its text.
 * Ported from `src/modifyQuery.ts` of the Loki plugin 13.2.5 of Grafana (AGPL-3.0-only).
 */
internal class LogPipeline(
    private val query: String,
    private val selector: SyntaxNode,
    private val matchers: List<LabelMatcher>,
    private val stages: List<SyntaxNode>,
) {
    // The node of an empty selector also has the space after it.
    private val selectorEnd = selector.start + selector.textIn(query).trimEnd().length

    fun has(filter: LabelMatcher): Boolean = filter in matchers || stages.any { filterOf(it) == filter }

    fun with(
        filter: LabelMatcher,
        place: FilterPlace,
    ): String =
        when {
            has(filter) -> query
            place == FilterPlace.SELECTOR -> query.withSelector(matchers + filter)
            else -> query.replaceRange(startIndex = labelsEnd(), endIndex = labelsEnd(), replacement = " | $filter")
        }

    // From the end to the start, so the places of the nodes before a change stay correct.
    fun without(filter: LabelMatcher): String {
        val shorter =
            stages.filter { filterOf(it) == filter }.asReversed().fold(query) { text, stage ->
                text.take(stage.start).trimEnd(' ') + text.drop(stage.end)
            }
        return if (filter in matchers) shorter.withSelector(matchers - filter) else shorter
    }

    private fun String.withSelector(matchers: List<LabelMatcher>) =
        replaceRange(startIndex = selector.start, endIndex = selectorEnd, replacement = "${BuilderQuery(matchers)}")

    // A filter needs the labels of the parsers, and must not be behind a stage that writes another line.
    private fun labelsEnd(): Int =
        stages.lastOrNull { stage -> stage.children.any { it.name in LABEL_STAGES } }?.end ?: selectorEnd

    private fun filterOf(stage: SyntaxNode): LabelMatcher? =
        stage.child(LogqlNodes.LABEL_FILTER)?.let { onlyMatcherIn(it, query) }

    companion object {
        private val LABEL_STAGES =
            setOf(
                LogqlNodes.LABEL_FILTER,
                "LabelParser",
                "LogfmtParser",
                "JsonExpressionParser",
                "LogfmtExpressionParser",
                "LabelFormatExpr",
            )

        fun read(query: String): LogPipeline? {
            val nodes = LogqlGrammar.parse(query).preorder().toList()
            val selector = nodes.singleOrNull { it.name == LogqlNodes.SELECTOR }
            val matchers = selector?.textIn(query)?.toBuilderQuery()?.matchers
            val hasError = nodes.any { it.isError && !it.isMissingMatcher(query) }
            return if (matchers == null || hasError) {
                null
            } else {
                LogPipeline(
                    query = query,
                    selector = selector,
                    matchers = matchers,
                    stages = nodes.filter { it.name == LogqlNodes.STAGE },
                )
            }
        }
    }
}
