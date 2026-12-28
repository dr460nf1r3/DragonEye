package org.dr460nf1r3.dragoneye.core.query.rule

import org.dr460nf1r3.dragoneye.core.query.promql.SeriesSelector
import org.dr460nf1r3.dragoneye.core.query.promql.canMeet
import org.dr460nf1r3.dragoneye.core.query.promql.selectorsIn

private const val DEEPEST = 5

/** Finds the alerting rules that read the same series as a chart. */
public class ChartRules(
    rules: List<Rule>,
) {
    private val recorded =
        rules.filterIsInstance<Rule.Recording>().groupBy({ it.name }) { rule -> selectorsIn(rule.expression) }
    private val alerting =
        rules.filterIsInstance<Rule.Alerting>().map { rule ->
            rule to withRecorded(selectorsIn(rule.expression)).map { it.selector }.toSet()
        }

    /** The [expressions] are the queries of one chart, with all variables replaced. */
    public fun matching(expressions: List<String>): List<ChartRule> {
        val shown = withRecorded(expressions.flatMap(::selectorsIn))
        return alerting.mapNotNull { (rule, selectors) ->
            val common = shown.filter { read -> selectors.any(read.selector::canMeet) }
            if (common.isEmpty()) null else ChartRule(rule, common)
        }
    }

    // A recording rule has another name than the series that it reads, so both names count.
    private fun withRecorded(selectors: List<SeriesSelector>): Set<ReadSelector> =
        selectors.flatMapTo(mutableSetOf()) { origin ->
            readFor(origin).map { ReadSelector(selector = it, origin = origin) }
        }

    private fun readFor(origin: SeriesSelector): Set<SeriesSelector> {
        val found = mutableSetOf(origin)
        val visited = mutableSetOf<String>()
        var names = listOf(origin.metric)
        repeat(DEEPEST) {
            val next = names.filter(visited::add).flatMap { name -> recorded[name].orEmpty().flatten() }
            found += next
            names = next.map(SeriesSelector::metric)
        }
        return found
    }
}
