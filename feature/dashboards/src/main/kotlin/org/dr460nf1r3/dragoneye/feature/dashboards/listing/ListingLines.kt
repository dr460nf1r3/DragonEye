package org.dr460nf1r3.dragoneye.feature.dashboards.listing

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.chart.data.worst
import org.dr460nf1r3.dragoneye.core.ui.status.Severity

@Immutable
internal data class ListingLines<out T : ListingLine>(
    val values: List<T>,
)

/** The number of entries after the first [shown] lines. */
internal fun ListingLines<*>.hiddenAfter(shown: Int): Int =
    values.drop(shown).count { it.role == ListingLine.Role.ENTRY }

/** The worst state after the first [shown] lines, so that a card does not look good while it hides a problem. */
internal fun ListingLines<*>.worstAfter(shown: Int): Severity? = values.drop(shown).map { it.state }.worst()

/** The number of lines without the headings after the last entry of the first [fitting] lines. */
internal fun ListingLines<*>.withoutLastHeading(fitting: Int): Int =
    fitting - values.take(fitting).takeLastWhile { it.role == ListingLine.Role.HEADING }.size
