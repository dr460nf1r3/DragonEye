package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/** All [rows] with their value at the [cursor], or with their last value without one. */
@Composable
internal fun CursorLegend(
    rows: StableList<CursorRow>,
    cursor: Long?,
    axis: ViewAxis,
    modifier: Modifier = Modifier,
) {
    CursorValues(
        title = cursor?.let(axis::textOf) ?: stringResource(axis.restingTitle()),
        rows = rows,
        cursor = cursor,
        modifier = modifier,
    )
}

/** The [title] says what the values of the [rows] belong to. */
@Composable
internal fun CursorValues(
    title: String,
    rows: StableList<CursorRow>,
    cursor: Long?,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        ReadOut(title)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.lineGap)) {
            items(rows) { row ->
                val value = row.valueAt(cursor)
                LegendRow {
                    LegendMark(value.mark)
                    LegendText(row.name, Modifier.weight(1f))
                    LegendValue(value.text)
                }
            }
        }
    }
}

// The last value has a meaning only where the values have an order in time.
@StringRes
private fun ViewAxis.restingTitle(): Int = if (isTime) R.string.chart_last else R.string.chart_no_place
