package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import org.dr460nf1r3.dragoneye.core.chart.ChartDescription
import org.dr460nf1r3.dragoneye.core.chart.R

// Nobody listens to a hundred series.
private const val MAX_SERIES = 10

/** The sentence that a screen reader says instead of the marks. */
@Composable
internal fun descriptionText(description: ChartDescription): String {
    val series =
        description.series.take(MAX_SERIES).map { single ->
            val last = single.last.ifEmpty { stringResource(R.string.chart_no_data) }
            if (single.lowest == null || single.highest == null) {
                stringResource(R.string.chart_series_value, single.name, last)
            } else {
                stringResource(R.string.chart_series_range, single.name, last, single.lowest, single.highest)
            }
        }
    val rest = description.series.size - series.size
    val end = if (rest > 0) listOf(pluralStringResource(R.plurals.chart_more, count = rest, rest)) else emptyList()
    val body = series.ifEmpty { listOf(stringResource(R.string.chart_no_data)) } + end
    return (listOf(description.title).filter { it.isNotEmpty() } + body).joinToString(". ")
}

/** The marks have no meaning for a screen reader, so the [text] stands for all of them. */
internal fun Modifier.describedAs(text: String): Modifier = clearAndSetSemantics { contentDescription = text }
