package org.dr460nf1r3.dragoneye.core.query.filter

import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter.Operator
import org.dr460nf1r3.dragoneye.core.query.lezer.SyntaxNode
import org.dr460nf1r3.dragoneye.core.query.promql.NodeName
import org.dr460nf1r3.dragoneye.core.query.promql.PromqlGrammar
import org.dr460nf1r3.dragoneye.core.query.promql.child
import org.dr460nf1r3.dragoneye.core.query.promql.textIn

private val MACRO = Regex("""[$]\{__\w+\}|[$]__\w+""")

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
        val isReadable = tree.preorder().none { it.isError || it.hasAlternatives() }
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
        val all = filters.map(::matcherOf).fold(present) { matchers, matcher -> matchers.with(matcher) }
        val name = if (braces == null) selector.textIn(query) else query.substring(selector.start until braces.start)
        val texts = all.joinToString(", ") { it.label + it.operator + it.value }
        return if (all == present) selector.textIn(query) else "$name{$texts}"
    }

    // A filter that is there with another operator gets the one of the user.
    private fun List<Matcher>.with(added: Matcher): List<Matcher> {
        val isPresent = any { it.isLike(added) }
        return if (isPresent) map { if (it.isLike(added)) it.copy(operator = added.operator) else it } else this + added
    }

    private fun treeOf(query: String): SyntaxNode = PromqlGrammar.parse(withNumbers(query))

    // The grammar has no macros of Grafana. A number of the same length can be at each place of a macro.
    private fun withNumbers(query: String): String = MACRO.replace(query) { macro -> "9".repeat(macro.value.length) }

    private fun SyntaxNode.selectors(): Sequence<SyntaxNode> = preorder().filter { it.name == NodeName.SELECTOR }

    // A filter behind one alternative of `{a="1" or b="2"}` would not count for the other one.
    private fun SyntaxNode.hasAlternatives() = name == NodeName.BRACES && children.any { it.name == "Or" }
}
