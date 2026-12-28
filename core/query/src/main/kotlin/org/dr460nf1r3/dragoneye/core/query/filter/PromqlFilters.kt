package org.dr460nf1r3.dragoneye.core.query.filter

import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter.Operator
import org.dr460nf1r3.dragoneye.core.lezer.SyntaxNode
import org.dr460nf1r3.dragoneye.core.query.promql.NodeName
import org.dr460nf1r3.dragoneye.core.query.promql.PromqlGrammar

private val MACRO = Regex("""[$]\{__[A-Za-z0-9_]+\}|[$]__[A-Za-z0-9_]+""")

/**
 * Adds the filters of a dashboard to a query, as matchers of each selector.
 * Ported from `packages/grafana-prometheus/src/add_label_to_query.ts` of the Prometheus plugin 13.2.5 for
 * Grafana 13.4.0 (AGPL-3.0-only).
 */
public object PromqlFilters {
    /** PromQL compares a label only as a text. */
    public val operators: List<Operator> =
        listOf(
            Operator.EQUAL,
            Operator.NOT_EQUAL,
            Operator.ONE_OF,
            Operator.NONE_OF,
            Operator.MATCHES,
            Operator.NOT_MATCHES,
        )

    /**
     * Null if a selector would stay without a filter, because the app cannot read the [query] or PromQL does not have
     * the operator.
     */
    public fun filtered(
        query: String,
        filters: List<LabelFilter>,
    ): String? {
        val tree = treeOf(query)
        val isReadable = tree.preorder().none { it.isError }
        return if (isReadable && filters.all { it.operator in operators }) {
            tree.selectors().toList().asReversed().fold(query) { text, selector ->
                text.replaceRange(
                    startIndex = selector.start,
                    endIndex = selector.end,
                    replacement = withMatchers(selector, query, filters),
                )
            }
        } else {
            null
        }
    }

    /** The selectors without their time range, for example `up{job="node"}`. */
    public fun selectorsIn(query: String): List<String> =
        treeOf(query)
            .selectors()
            .map { it.textIn(query) }
            .distinct()
            .toList()

    /** The filters as a list of matchers without braces. */
    public fun textOf(filters: List<LabelFilter>): String =
        filters.map(::matcherOf).joinToString(",") { it.label + it.operator + it.value }

    private fun withMatchers(
        selector: SyntaxNode,
        query: String,
        filters: List<LabelFilter>,
    ): String {
        val braces = selector.child(NodeName.BRACES)
        val present =
            braces
                ?.children
                .orEmpty()
                .map { matcherOf(it, query) ?: Matcher(it.textIn(query)) }
        val added = filters.map(::matcherOf)
        val all = added.fold(present) { matchers, matcher -> matchers.with(matcher, added) }
        val name = if (braces == null) selector.textIn(query) else query.substring(selector.start until braces.start)
        val texts = all.joinToString(", ") { it.label + it.operator + it.value }
        return if (all == present) selector.textIn(query) else "$name{$texts}"
    }

    // A filter that is there with another operator gets the one of the user, but never one of the other [filters].
    private fun List<Matcher>.with(
        added: Matcher,
        filters: List<Matcher>,
    ): List<Matcher> {
        val changed =
            map { matcher ->
                val isOther = filters.any { it.isLike(matcher) && it.operator == matcher.operator }
                if (matcher.isLike(added) && !isOther) matcher.copy(operator = added.operator) else matcher
            }
        val isPresent = changed.any { it.isLike(added) && it.operator == added.operator }
        return if (isPresent) changed else changed + added
    }

    private fun treeOf(query: String): SyntaxNode = PromqlGrammar.parse(withNumbers(query))

    // The grammar has no macros of Grafana. A number of the same length can be at each place of a macro.
    private fun withNumbers(query: String): String = MACRO.replace(query) { macro -> "9".repeat(macro.value.length) }

    private fun SyntaxNode.selectors(): Sequence<SyntaxNode> = preorder().filter { it.name == NodeName.SELECTOR }
}
