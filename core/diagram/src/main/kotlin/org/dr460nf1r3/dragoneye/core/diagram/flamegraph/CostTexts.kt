package org.dr460nf1r3.dragoneye.core.diagram.flamegraph

import android.content.res.Resources
import org.dr460nf1r3.dragoneye.core.chart.mark.ShownField
import org.dr460nf1r3.dragoneye.core.diagram.R
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneFact
import java.text.NumberFormat
import java.util.Locale

private const val GONE = -1.0
private const val MINUS = '\u2212'

/** Writes the costs of a [profile] with the unit of its [field]. */
internal class CostTexts(
    profile: Profile,
    private val field: ShownField,
    private val words: Resources,
    locale: Locale,
) {
    private val change =
        CostChange(
            baseline = profile.totalOf(profile.baseline),
            comparison = profile.comparison?.let(profile::totalOf) ?: 0.0,
        )
    private val shares = NumberFormat.getPercentInstance(locale).apply { maximumFractionDigits = 2 }
    private val changes = NumberFormat.getPercentInstance(locale).apply { maximumFractionDigits = 1 }

    fun valueOf(cost: Double): String = field.textOf(cost)

    /** The text in the bar of a call. */
    fun titleOf(cost: FunctionCost): String =
        words.getString(R.string.diagram_value_share, shortNameOf(cost.name), valueOf(cost.total + (cost.later ?: 0.0)))

    /**
     * From -1 to 1, or 0 if one of the profiles is empty.
     * Ported from packages/grafana-flamegraph/src/FlameGraph/colors.ts of Grafana 13.4.0 (Apache-2.0).
     */
    fun shownChangeOf(cost: FunctionCost): Double =
        if (change.isComparable) changeOf(cost).coerceIn(minimumValue = -1.0, maximumValue = 1.0) else 0.0

    fun changeOf(cost: FunctionCost): Double = change.between(before = cost.total, after = cost.later ?: 0.0)

    /** The own cost and the total cost, or the costs before and after with their change. */
    fun factsOf(cost: FunctionCost): List<PlaneFact> =
        if (cost.later == null) {
            listOf(
                fact(R.string.diagram_own, withShare(cost = cost.own, share = change.shareBefore(cost.own))),
                fact(R.string.diagram_total, withShare(cost = cost.total, share = change.shareBefore(cost.total))),
            )
        } else {
            listOf(
                fact(R.string.diagram_before, withShare(cost = cost.total, share = change.shareBefore(cost.total))),
                fact(R.string.diagram_after, withShare(cost = cost.later, share = change.shareAfter(cost.later))),
                fact(R.string.diagram_change, changeText(changeOf(cost))),
            )
        }

    private fun fact(
        name: Int,
        value: String,
    ) = PlaneFact(name = words.getString(name), value = value)

    private fun withShare(
        cost: Double,
        share: Double,
    ) = words.getString(R.string.diagram_value_share, valueOf(cost), shares.format(share))

    private fun changeText(change: Double): String =
        when {
            change == Double.POSITIVE_INFINITY -> words.getString(R.string.diagram_new)
            change == GONE -> words.getString(R.string.diagram_gone)
            change > 0 -> "+" + changes.format(change)
            else -> changes.format(change).replace(oldChar = '-', newChar = MINUS)
        }
}
