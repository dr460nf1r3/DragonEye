package org.dr460nf1r3.dragoneye.core.chart.plot

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.chart.data.FieldExtent
import org.dr460nf1r3.dragoneye.core.chart.panel.StableList

// Nobody listens to a hundred series.
private const val MAX_SENTENCES = 11

/** The first [sentences] and the number of the others. */
@Composable
@ReadOnlyComposable
internal fun shortened(sentences: StableList<String>): List<String> {
    val rest = sentences.size - MAX_SENTENCES
    val more = if (rest > 0) listOf(pluralStringResource(R.plurals.chart_more, count = rest, rest)) else emptyList()
    return sentences.take(MAX_SENTENCES) + more
}

@Composable
@ReadOnlyComposable
internal fun FieldExtent.sentence(): String =
    if (ends == null) {
        stringResource(R.string.chart_series_value, name, stringResource(R.string.chart_no_data))
    } else {
        stringResource(R.string.chart_extent, name, ends.first, ends.second)
    }
