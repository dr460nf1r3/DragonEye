package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.ChartColor
import org.dr460nf1r3.dragoneye.core.chart.data.TableCell
import org.dr460nf1r3.dragoneye.core.chart.data.TableColumn
import org.dr460nf1r3.dragoneye.core.chart.draw.BarShape
import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.chart.theme.gradientBackground
import org.dr460nf1r3.dragoneye.core.chart.theme.gradientOf
import org.dr460nf1r3.dragoneye.core.chart.theme.rememberChartColors
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle.Look
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.BarGauge.ValueMode
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle.Alignment as CellAlignment

private const val WRAPPED_LINES = 8
private val BAR_HEIGHT = 18.dp

@Composable
internal fun Cell(
    cell: TableCell,
    column: TableColumn,
    isLink: Boolean,
    modifier: Modifier = Modifier,
) {
    when (val look = column.look) {
        is Look.Gauge -> {
            GaugeCell(cell = cell, column = column, look = look, isLink = isLink, modifier = modifier)
        }

        Look.Pill -> {
            PillCell(cell = cell, column = column, isLink = isLink, modifier = modifier)
        }

        Look.Plain, Look.ColoredText, is Look.ColoredBackground -> {
            TextCell(cell = cell, column = column, isLink = isLink, modifier = modifier)
        }
    }
}

@Composable
private fun TextCell(
    cell: TableCell,
    column: TableColumn,
    isLink: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = rememberChartColors()
    val background = column.look as? Look.ColoredBackground
    val severity = (cell.color as? ChartColor.Meaning)?.severity
    val container = cell.color?.takeIf { background != null }?.let(colors::containerOf)
    val filled =
        container?.let { own ->
            val ends = if (background?.isGradient == true) colors.gradientOf(own) else listOf(own.color, own.color)
            Modifier.padding(1.dp).clip(MaterialTheme.shapes.small).gradientBackground(ends)
        }
    val color = container?.onColor ?: cell.color?.let(colors::colorOf) ?: colors.text
    CellRow(column, modifier.then(filled ?: Modifier)) {
        severity?.let { SeverityIcon(it, color = color) }
        CellText(text = cell.display.text, color = color, isWrapped = column.isWrapped)
        if (isLink) LinkMark()
    }
}

@Composable
private fun GaugeCell(
    cell: TableCell,
    column: TableColumn,
    look: Look.Gauge,
    isLink: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = rememberChartColors()
    val color = cell.color ?: ChartColor.Slot(0)
    val share =
        cell.display.share
            .toFloat()
            .coerceIn(minimumValue = 0f, maximumValue = 1f)
    val bar = BarShape(color = color, ranges = column.ranges, mode = look.displayMode, isVertical = false)
    CellRow(column, modifier) {
        AnimatedBar(bar = bar, share = share, modifier = Modifier.weight(1f).height(BAR_HEIGHT))
        if (look.valueMode != ValueMode.HIDDEN) {
            val meaning = (color as? ChartColor.Meaning)?.takeIf { look.valueMode == ValueMode.COLOR }
            CellText(cell.display.text, meaning?.let(colors::colorOf) ?: colors.text, isWrapped = false)
        }
        if (isLink) LinkMark()
    }
}

@Composable
private fun PillCell(
    cell: TableCell,
    column: TableColumn,
    isLink: Boolean,
    modifier: Modifier = Modifier,
) {
    CellRow(column, modifier) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            maxLines = if (column.isWrapped) WRAPPED_LINES else 1,
        ) {
            cell.pills.forEach { pill -> PillText(pill) }
        }
        if (isLink) LinkMark()
    }
}

@Composable
private fun PillText(
    pill: TableCell.Pill,
    modifier: Modifier = Modifier,
) {
    val colors = rememberChartColors()
    val background = colors.colorOf(pill.color)
    Text(
        text = pill.text,
        color = colors.textOn(background),
        style = MaterialTheme.typography.labelMedium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier =
            modifier
                .clip(MaterialTheme.shapes.small)
                .background(background)
                .padding(horizontal = 6.dp, vertical = 1.dp),
    )
}

@Composable
private fun CellRow(
    column: TableColumn,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val alignment =
        when (column.alignment) {
            CellAlignment.AUTO, CellAlignment.LEFT -> Alignment.Start
            CellAlignment.CENTER -> Alignment.CenterHorizontally
            CellAlignment.RIGHT -> Alignment.End
        }
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp, alignment),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.padding(CELL_PADDING),
        content = content,
    )
}

@Composable
private fun CellText(
    text: String,
    color: Color,
    isWrapped: Boolean,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        color = color,
        style = MaterialTheme.typography.bodyMedium,
        maxLines = if (isWrapped) WRAPPED_LINES else 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}
