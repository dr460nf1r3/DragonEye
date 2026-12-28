package org.dr460nf1r3.dragoneye.feature.dashboards.listing

import androidx.compose.runtime.Immutable

@Immutable
internal data class ListingLines<out T : ListingLine>(
    val values: List<T>,
)

/** The number of entries after the first [shown] lines. */
internal fun ListingLines<*>.hiddenAfter(shown: Int): Int =
    values.drop(shown).count { it.role == ListingLine.Role.ENTRY }

/**
 * How many lines are visible in the [space]. If this is not all of them, there is also a line with the number of
 * the others, which has the height [more]. The [heights] can end early, after the first line that does not fit.
 */
internal fun ListingLines<*>.fittingIn(
    space: Int,
    heights: List<Int>,
    more: Int,
): Int {
    val ends = heights.runningReduce(Int::plus)
    val isComplete = ends.size == values.size && ends.all { it <= space }
    return if (isComplete) {
        values.size
    } else {
        val fitting = ends.count { it + more <= space }
        fitting - values.take(fitting).takeLastWhile { it.role == ListingLine.Role.HEADING }.size
    }
}
