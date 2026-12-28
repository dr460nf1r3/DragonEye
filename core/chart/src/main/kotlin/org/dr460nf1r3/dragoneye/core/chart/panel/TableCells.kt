package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle.Alignment as CellAlignment
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

private const val WRAPPED_LINES = 8
private val BAR_HEIGHT = 18.dp
private val TREND_HEIGHT = 20.dp

@Composable
internal fun Cell(
    cell: TableCell,
    column: TableColumn,
    valueWidth: Dp,
    window: LongRange?,
    modifier: Modifier = Modifier,
) {
    if (column.hasTables) {
        OpenerCell(cell, modifier)
    } else {
        ValueCell(cell = cell, column = column, valueWidth = valueWidth, window = window, modifier = modifier)
    }
}

@Composable
private fun ValueCell(
    cell: TableCell,
    column: TableColumn,
    valueWidth: Dp,
    window: LongRange?,
    modifier: Modifier = Modifier,
) {
    when (val look = column.look) {
        is Look.Gauge -> {
            GaugeCell(cell = cell, column = column, look = look, valueWidth = valueWidth, modifier = modifier)
        }

        is Look.Sparkline -> {
            TrendCell(cell = cell, column = column, valueWidth = valueWidth, window = window, modifier = modifier)
        }

        Look.Pill -> {
            PillCell(cell = cell, column = column, modifier = modifier)
        }

        Look.Links -> {
            LinksCell(cell = cell, column = column, modifier = modifier)
        }

        Look.Plain, Look.ColoredText, is Look.ColoredBackground -> {
            TextCell(cell = cell, column = column, modifier = modifier)
        }
    }
}

// Tells that the row has tables of its own.
@Composable
private fun OpenerCell(
    cell: TableCell,
    modifier: Modifier = Modifier,
) {
    Box(contentAlignment = Alignment.Center, modifier = modifier) {
        if (cell.tables.isNotEmpty()) {
            Icon(
                painter = painterResource(Icons.drawable.ui_expand),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TrendCell(
    cell: TableCell,
    column: TableColumn,
    valueWidth: Dp,
    window: LongRange?,
    modifier: Modifier = Modifier,
) {
    val colors = rememberChartColors()
    val trend = rememberTrend(cell)
    val hasValue = trend?.isEmpty() == true || (column.look as? Look.Sparkline)?.isValueHidden != true
    val value: @Composable (Modifier) -> Unit = { inner ->
        if (hasValue) CellText(cell = cell, color = colors.text, modifier = inner)
    }
    CellRow(column, modifier) {
        cell.color?.severity?.let { SeverityIcon(it) }
        val isLast = column.alignment == CellAlignment.RIGHT
        if (!isLast) value(Modifier.widthIn(min = valueWidth))
        if (!trend.isNullOrEmpty()) {
            Sparkline(
                samples = trend,
                window = window,
                color = colors.colorOf(cell.color ?: ChartColor.Slot(0)),
                modifier = Modifier.weight(1f).height(TREND_HEIGHT),
            )
        }
        if (isLast) value(Modifier.widthIn(min = valueWidth))
    }
}

private val TableCell.hasPage: Boolean get() = links.any { it.target !is ResolvedLink.Target.Refused }

@Composable
private fun LinksCell(
    cell: TableCell,
    column: TableColumn,
    modifier: Modifier = Modifier,
) {
    CellRow(column, modifier) {
        Text(
            text = column.shownText(cell),
            color = MaterialTheme.colorScheme.run { if (cell.hasPage) primary else onSurfaceVariant },
            style = MaterialTheme.typography.bodyMedium,
            maxLines = if (column.isWrapped) WRAPPED_LINES else 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun TextCell(
    cell: TableCell,
    column: TableColumn,
    modifier: Modifier = Modifier,
) {
    val colors = rememberChartColors()
    val background = column.look as? Look.ColoredBackground
    val severity = cell.color?.severity
    val container = cell.color?.takeIf { background != null }?.let(colors::containerOf)
    val filled =
        container?.let { own ->
            val ends = if (background?.isGradient == true) colors.gradientOf(own) else listOf(own.color, own.color)
            Modifier.padding(1.dp).clip(MaterialTheme.shapes.small).gradientBackground(ends)
        }
    val color = container?.onColor ?: colors.textColorOf(cell.color)
    CellRow(column, modifier.then(filled ?: Modifier)) {
        severity?.let { SeverityIcon(it, color = color) }
        CellText(cell = cell, color = color, isWrapped = column.isWrapped)
    }
}

@Composable
private fun GaugeCell(
    cell: TableCell,
    column: TableColumn,
    look: Look.Gauge,
    valueWidth: Dp,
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
        color.severity?.let { SeverityIcon(it) }
        AnimatedBar(bar = bar, share = share, modifier = Modifier.weight(1f).height(BAR_HEIGHT))
        if (look.valueMode != ValueMode.HIDDEN) {
            val text = if (look.valueMode == ValueMode.COLOR) colors.textColorOf(color) else colors.text
            CellText(
                cell = cell,
                color = text,
                modifier = Modifier.widthIn(min = valueWidth),
                align = TextAlign.End,
            )
        }
    }
}

@Composable
private fun PillCell(
    cell: TableCell,
    column: TableColumn,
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
    }
}

@Composable
private fun PillText(
    pill: TableCell.Pill,
    modifier: Modifier = Modifier,
) {
    val colors = rememberChartColors()
    val background = colors.colorOf(pill.color)
    val color = colors.textOn(background)
    Row(
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.iconGap),
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            modifier
                .clip(MaterialTheme.shapes.small)
                .background(background)
                .padding(horizontal = 6.dp, vertical = 1.dp),
    ) {
        pill.color.severity?.let { SeverityIcon(it, color = color) }
        Text(
            text = pill.text,
            color = color,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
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
    cell: TableCell,
    color: Color,
    modifier: Modifier = Modifier,
    isWrapped: Boolean = false,
    align: TextAlign? = null,
) {
    Text(
        text = cell.display.text,
        color = color,
        textAlign = align,
        textDecoration = if (cell.hasPage) TextDecoration.Underline else null,
        style = MaterialTheme.typography.bodyMedium,
        maxLines = if (isWrapped) WRAPPED_LINES else 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}
