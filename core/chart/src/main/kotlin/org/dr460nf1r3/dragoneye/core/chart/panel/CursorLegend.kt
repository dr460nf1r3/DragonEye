package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataPoint
import org.dr460nf1r3.dragoneye.core.ui.layout.StableList
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

// Nobody listens to a hundred values.
private const val SPOKEN_VALUES = 10

/** All [rows] with their value at the [cursor], or with their last value without one. */
@Composable
internal fun CursorLegend(
    rows: StableList<CursorRow>,
    cursor: Long?,
    axis: ViewAxis,
    modifier: Modifier = Modifier,
    onPoint: ((DataPoint) -> Unit)? = null,
) {
    CursorValues(
        title = cursor?.let(axis::textOf) ?: stringResource(axis.restingTitle()),
        rows = rows,
        cursor = cursor,
        modifier = modifier,
        onPoint = onPoint,
    )
}

/** The [title] says what the values of the [rows] belong to. A screen reader says both when the [cursor] moves. */
@Composable
internal fun CursorValues(
    title: String,
    rows: StableList<CursorRow>,
    cursor: Long?,
    modifier: Modifier = Modifier,
    onPoint: ((DataPoint) -> Unit)? = null,
) {
    Column(modifier) {
        ReadOut(title, spoken = cursor?.let { "$title. ${spokenValues(rows, it)}" })
        LazyColumn(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.lineGap)) {
            items(rows) { row ->
                val value = row.valueAt(cursor)
                LegendRow(Modifier.opens(value.point, onPoint)) {
                    LegendMark(value.mark)
                    LegendText(row.name, Modifier.weight(1f))
                    LegendValue(value.text)
                    if (value.point != null && onPoint != null) LinkMark()
                }
            }
        }
    }
}

@Composable
private fun spokenValues(
    rows: StableList<CursorRow>,
    cursor: Long,
): String {
    val values =
        rows.take(SPOKEN_VALUES).map { row ->
            val value = row.valueAt(cursor)
            val text = value.mark?.let { value.text.withState(it.color) } ?: value.text
            stringResource(R.string.chart_series_value, row.name, text)
        }
    val more = rows.size - values.size
    val end = if (more > 0) pluralStringResource(R.plurals.chart_more, count = more, more) else null
    return (values + listOfNotNull(end)).joinToString()
}

// The last value has a meaning only where the values have an order in time.
@StringRes
private fun ViewAxis.restingTitle(): Int = if (isTime) R.string.chart_last else R.string.chart_no_place
