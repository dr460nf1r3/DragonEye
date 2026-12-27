package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.chart.data.ChartSeries
import org.dr460nf1r3.dragoneye.core.chart.data.TimeSeriesModel
import org.dr460nf1r3.dragoneye.core.chart.data.cursorSeries
import org.dr460nf1r3.dragoneye.core.chart.format.CellValue
import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.chart.format.dateTimeText
import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.chart.math.valueNear
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

private const val SMALLEST_SHARE = 0.05

/** All series with their value at the [cursor], or with their last value without one. */
@Composable
internal fun CursorLegend(
    model: TimeSeriesModel,
    cursor: Long?,
    region: Region,
    modifier: Modifier = Modifier,
) {
    val distance = ((model.window.last - model.window.first) * SMALLEST_SHARE).toLong()
    val title = cursor?.let { dateTimeText(it, region) } ?: stringResource(R.string.chart_last)
    Column(modifier) {
        Text(
            text = title,
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.titleSmallEmphasized,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        LazyColumn(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.lineGap)) {
            items(model.cursorSeries()) { series ->
                LegendRow {
                    LegendMark(LegendItem(series.field.name, series.color))
                    LegendText(series.field.name, Modifier.weight(1f))
                    Text(
                        text = series.textAt(cursor, distance),
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.bodyMediumEmphasized,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

private fun ChartSeries.textAt(
    cursor: Long?,
    distance: Long,
): String {
    val value =
        if (cursor == null) {
            samples.lastOrNull { it.value != null }?.value
        } else {
            samples.valueNear(cursor, distance)
        }
    return value?.let { field.display.show(CellValue.Number(it)).text } ?: NO_VALUE
}

private const val NO_VALUE = "\u2013"
