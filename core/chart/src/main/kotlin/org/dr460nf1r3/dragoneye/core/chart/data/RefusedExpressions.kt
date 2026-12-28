package org.dr460nf1r3.dragoneye.core.chart.data

import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateListOf
import org.dr460nf1r3.dragoneye.core.dashboard.model.RefusedRegex
import org.dr460nf1r3.dragoneye.core.dashboard.regex.SlowRegexException
import org.dr460nf1r3.dragoneye.core.dashboard.variables.DashboardRegex

/**
 * The expressions that a panel does not use, for its notices. The engine finds most of them before the drawing. The
 * drawing adds an expression that is only slow for a text that it makes itself, for example a part of a value.
 */
@Stable
internal class RefusedExpressions(
    private val known: List<RefusedRegex> = emptyList(),
) {
    private val found = mutableStateListOf<RefusedRegex>()

    val all: List<RefusedRegex> get() = known + found

    /** Null if the app cannot use the [expression]. A refused expression does not run again. */
    fun <T> resultOf(
        expression: String,
        search: (DashboardRegex) -> T,
    ): T? =
        if (all.any { it.expression == expression }) {
            null
        } else {
            try {
                val regex = DashboardRegex.parse(expression)
                if (regex == null) found += RefusedRegex(expression, isSlow = false)
                regex?.let(search)
            } catch (_: SlowRegexException) {
                found += RefusedRegex(expression, isSlow = true)
                null
            }
        }
}
