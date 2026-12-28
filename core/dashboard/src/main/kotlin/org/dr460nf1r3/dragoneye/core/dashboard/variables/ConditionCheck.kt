package org.dr460nf1r3.dragoneye.core.dashboard.variables

import org.dr460nf1r3.dragoneye.core.dashboard.CalculationThreads
import org.dr460nf1r3.dragoneye.core.dashboard.model.Condition
import org.dr460nf1r3.dragoneye.core.dashboard.model.Condition.OnVariable.Comparison
import org.dr460nf1r3.dragoneye.core.dashboard.model.Conditions
import org.dr460nf1r3.dragoneye.core.dashboard.model.isMetWith
import org.dr460nf1r3.dragoneye.core.dashboard.regex.SlowRegexException
import org.dr460nf1r3.dragoneye.core.dashboard.regex.StepBudget
import org.dr460nf1r3.dragoneye.core.dashboard.time.QueryInterval
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import java.time.Duration

private const val ALL_TEXT = "All"

/**
 * Decides which rows and panels are visible, as far as this is possible without the results of the panels.
 *
 * Ported from
 * `public/app/features/dashboard-scene/conditional-rendering/conditions/ConditionalRenderingVariable.tsx`
 * of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal class ConditionCheck(
    private val range: TimeRange,
    private val threads: CalculationThreads,
    private val steps: StepBudget,
) {
    /** The part of the [conditions] that needs a result is in [Verdict.open]. */
    suspend fun check(
        conditions: Conditions?,
        values: ConditionValues,
    ): Verdict {
        val items = conditions?.items.orEmpty()
        val open = items.filterIsInstance<Condition.OnData>()
        val decided = items.mapNotNull { isMet(it, values) }
        val isDecided = open.isEmpty() || decided.any { it != conditions?.isEachNeeded }
        return if (isDecided) {
            Verdict(isVisible = conditions?.isMetWith(decided) != false)
        } else {
            Verdict(isVisible = true, open = conditions?.copy(items = open))
        }
    }

    // Null if the condition says nothing, for example because its variable does not exist.
    private suspend fun isMet(
        condition: Condition,
        values: ConditionValues,
    ): Boolean? =
        when (condition) {
            is Condition.OnData -> null
            is Condition.OnTimeRange -> isShort(condition.longest)
            is Condition.OnVariable -> values.find(condition.name)?.let { isMet(condition, it) }
        }

    private fun isShort(longest: String): Boolean? =
        QueryInterval.parse(longest)?.let { Duration.between(range.start, range.end).toMillis() <= it }

    private suspend fun isMet(
        condition: Condition.OnVariable,
        value: ConditionValues.Value,
    ): Boolean {
        val isAll = value.isAll && condition.value.equals(ALL_TEXT, ignoreCase = true)
        return when (condition.comparison) {
            Comparison.EQUALS -> isAll || condition.value in value.texts
            Comparison.NOT_EQUALS -> !isAll && condition.value !in value.texts
            Comparison.MATCHES -> matches(condition.value, value.texts) != false
            Comparison.NOT_MATCHES -> matches(condition.value, value.texts) != true
        }
    }

    // Null if the pattern is not valid or too slow. Grafana then regards both comparisons as met.
    private suspend fun matches(
        pattern: String,
        texts: List<String>,
    ): Boolean? =
        try {
            DashboardRegex.parse(slashedPattern(pattern), steps)?.let { threads.stoppable { texts.any(it::finds) } }
        } catch (_: SlowRegexException) {
            null
        }

    /** What the variables around a row or a panel have. */
    fun interface ConditionValues {
        /** Null if there is no such variable, or if it has no value yet. */
        fun find(name: String): Value?

        data class Value(
            val texts: List<String>,
            val isAll: Boolean,
        )
    }

    data class Verdict(
        val isVisible: Boolean,
        val open: Conditions? = null,
    )
}
