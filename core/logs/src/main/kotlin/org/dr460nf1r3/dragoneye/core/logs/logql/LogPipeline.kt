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

    val hasMatchers: Boolean get() = matchers.isNotEmpty()
    val hasParser: Boolean get() = stages.any { stage -> stage.children.any { it.name in PARSERS } }

    fun hasMatcherFor(label: String): Boolean = matchers.any { it.name == label }

    fun has(filter: LabelMatcher): Boolean = filter in matchers || stages.any { filterOf(it) == filter }

    fun with(
        filter: LabelMatcher,
        place: FilterPlace,
    ): String =
        when {
            has(filter) -> query
            place == FilterPlace.SELECTOR -> query.withSelector(matchers + filter)
            else -> query.withLabelFilter(filter)
        }

    /**
     * Adds the filter to the [text], which is the query with changes behind this pipeline only. Null if a selector
     * cannot have the filter. The [others] are the filters of the same user, which stay as they are.
     */
    fun addTo(
        text: String,
        filter: LogqlFilter,
        place: FilterPlace,
        others: List<LogqlFilter>,
    ): String? {
        val kept = others.filterIsInstance<LogqlFilter.Text>().map { it.matcher }
        val changed = (filter as? LogqlFilter.Text)?.let { matchers.with(it.matcher, kept) }
        return when {
            place == FilterPlace.PIPELINE -> text.withLabelFilter(filter)
            changed == matchers -> text
            else -> changed?.let { text.withSelector(it) }
        }
    }

    // A matcher that is there with another operator gets the one of the user.
    private fun List<LabelMatcher>.with(
        added: LabelMatcher,
        kept: List<LabelMatcher>,
    ): List<LabelMatcher> {
        val changed = map { if (it.isLike(added) && it !in kept) added else it }
        return if (added in changed) changed else changed + added
    }

    private fun LabelMatcher.isLike(other: LabelMatcher) = name == other.name && value == other.value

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

    private fun String.withLabelFilter(filter: Any) =
        replaceRange(startIndex = labelsEnd(), endIndex = labelsEnd(), replacement = " | $filter")

    // A filter needs the labels of the parsers, and must not be behind a stage that writes another line.
    private fun labelsEnd(): Int =
        stages.lastOrNull { stage -> stage.children.any { it.name in LABEL_STAGES } }?.end ?: selectorEnd

    private fun filterOf(stage: SyntaxNode): LabelMatcher? =
        stage.child(LogqlNodes.LABEL_FILTER)?.let { onlyMatcherIn(it, query) }

    companion object {
        private val PARSERS =
            setOf("LabelParser", "LogfmtParser", "JsonExpressionParser", "LogfmtExpressionParser")
        private val LABEL_STAGES = PARSERS + LogqlNodes.LABEL_FILTER + "LabelFormatExpr"

        fun read(query: String): LogPipeline? = readAll(query)?.singleOrNull()

        /** The pipeline of each selector. Null if a part of the query is not readable. */
        fun readAll(query: String): List<LogPipeline>? {
            val nodes = LogqlGrammar.parse(query).preorder().toList()
            val selectors = nodes.filter { it.name == LogqlNodes.SELECTOR }
            val pipelines = selectors.mapNotNull { pipelineOf(it, query) }
            val hasError = nodes.any { it.isError && !it.isMissingMatcher(query) && it.parent("Range") == null }
            return pipelines.takeIf { !hasError && it.size == selectors.size }
        }

        private fun pipelineOf(
            selector: SyntaxNode,
            query: String,
        ): LogPipeline? =
            selector.textIn(query).toBuilderQuery()?.let { read ->
                val whole = selector.parent ?: selector
                LogPipeline(
                    query = query,
                    selector = selector,
                    matchers = read.matchers,
                    stages = whole.preorder().filter { it.name == LogqlNodes.STAGE }.toList(),
                )
            }
    }
}
