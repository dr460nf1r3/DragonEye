package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.chart.data.ChartColor
import org.dr460nf1r3.dragoneye.core.chart.draw.drawSeverityMark
import org.dr460nf1r3.dragoneye.core.chart.draw.hasDashes
import org.dr460nf1r3.dragoneye.core.chart.theme.rememberChartColors
import org.dr460nf1r3.dragoneye.core.dashboard.model.ReduceOptions.Calculation

private val LINE_LENGTH = 16.dp
private val LINE_WIDTH = 3.dp
private val DASH = 5.dp
private val VALUE_WIDTH = 72.dp
private val CORNER = 3.dp

// Two series fit next to each other on a phone.
private val NAME_WIDTH = 136.dp

/** The names of the series next to each other. At most [limit] of them are shown, because a panel is small. */
@Composable
internal fun CompactLegend(
    items: StableList<LegendItem>,
    limit: Int,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        items.take(limit).forEach { item ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LegendMark(item)
                LegendText(
                    (listOf(item.name) + item.values.values).joinToString("  "),
                    Modifier.widthIn(max = NAME_WIDTH),
                )
            }
        }
        MoreItems(items.size - limit)
    }
}

/** One row for each series, with its calculations in columns. */
@Composable
internal fun LegendTable(
    items: StableList<LegendItem>,
    limit: Int,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = modifier.fillMaxWidth()) {
        LegendRow {
            LegendText(stringResource(R.string.chart_name), Modifier.weight(1f))
            items.firstOrNull()?.run { values.keys }.orEmpty().forEach { calculation ->
                LegendText(stringResource(calculation.label()), Modifier.width(VALUE_WIDTH), TextAlign.End)
            }
        }
        items.take(limit).forEach { item ->
            LegendRow {
                LegendMark(item)
                LegendText(item.name, Modifier.weight(1f))
                item.values.values.forEach { value -> LegendText(value, Modifier.width(VALUE_WIDTH), TextAlign.End) }
            }
        }
        MoreItems(items.size - limit)
    }
}

@Composable
internal fun LegendRow(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth(),
        content = content,
    )
}

/** One line of text. Long names of series often have the same start, so the middle is left out. */
@Composable
internal fun LegendText(
    text: String,
    modifier: Modifier = Modifier,
    align: TextAlign = TextAlign.Start,
) {
    Text(
        text = text,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.labelMedium,
        textAlign = align,
        maxLines = 1,
        overflow = TextOverflow.MiddleEllipsis,
        modifier = modifier,
    )
}

@Composable
private fun MoreItems(count: Int) {
    if (count > 0) LegendText(pluralStringResource(R.plurals.chart_more, count = count, count))
}

/** The same line, block or shape as in the plot. */
@Composable
internal fun LegendMark(
    item: LegendItem,
    modifier: Modifier = Modifier,
) {
    val colors = rememberChartColors()
    Canvas(modifier.size(width = LINE_LENGTH, height = 10.dp)) {
        val color = colors.colorOf(item.color)
        val meaning = item.color as? ChartColor.Meaning
        val inset = LINE_WIDTH.toPx() / 2
        when {
            meaning != null -> {
                drawSeverityMark(severity = meaning.severity, color = color, center = center, diameter = size.height)
            }

            item.isFilled -> {
                drawRoundRect(color, cornerRadius = CornerRadius(CORNER.toPx()))
            }

            else -> {
                drawLine(
                    color = color,
                    start = Offset(x = inset, y = center.y),
                    end = Offset(x = size.width - inset, y = center.y),
                    strokeWidth = LINE_WIDTH.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect =
                        PathEffect
                            .dashPathEffect(floatArrayOf(DASH.toPx(), DASH.toPx()))
                            .takeIf { item.color.hasDashes() },
                )
            }
        }
    }
}

private fun Calculation.label(): Int =
    when (this) {
        Calculation.LAST -> R.string.chart_last
        Calculation.LAST_NOT_NULL -> R.string.chart_last_not_null
        Calculation.MEAN -> R.string.chart_mean
        Calculation.MIN -> R.string.chart_min
        Calculation.MAX -> R.string.chart_max
        Calculation.SUM -> R.string.chart_sum
    }
