package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.chart.data.PieItem
import org.dr460nf1r3.dragoneye.core.chart.data.texts
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataPoint
import org.dr460nf1r3.dragoneye.core.dashboard.model.PieChartContent.Part
import org.dr460nf1r3.dragoneye.core.ui.share.PictureNeeds
import org.dr460nf1r3.dragoneye.core.ui.state.StableList
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import kotlin.math.ceil

private val ROW_HEIGHT = 48.dp
private val LIST_PARTS = StableList(listOf(Part.VALUE, Part.PERCENT))

// The widest text is one of the longest ones, and to measure all of a thousand is slow.
private const val MEASURED_TEXTS = 5

/** As many rows as the height permits, and the number of the others. If only one fits, the number is in its line. */
@Composable
internal fun PieLegend(
    items: StableList<PieItem>,
    parts: StableList<Part>,
    modifier: Modifier = Modifier,
) {
    val style = MaterialTheme.typography.labelMedium
    val gap = MaterialTheme.spacing.lineGap
    val line = with(LocalDensity.current) { rememberPlotText(style).lineHeight.toDp() }
    BoxWithConstraints(modifier) {
        PictureNeeds { DpSize(width = 0.dp, height = (line + gap) * items.size - gap - maxHeight) }
        val fitting = ((maxHeight + gap) / (line + gap)).toInt().coerceAtLeast(1)
        val shown = if (items.size <= fitting) items else StableList(items.take(maxOf(a = fitting - 1, b = 1)))
        val widths = partWidths(shown, parts, style)
        Column(verticalArrangement = Arrangement.spacedBy(gap), modifier = Modifier.fillMaxWidth()) {
            shown.forEach { item ->
                LegendRow {
                    SliceName(item, Modifier.weight(1f))
                    item.texts(parts).zip(widths).forEach { (text, width) ->
                        LegendText(text, Modifier.widthIn(min = width), TextAlign.End)
                    }
                    if (fitting == 1) MoreItems(items.size - shown.size)
                }
            }
            if (fitting > 1) MoreItems(items.size - shown.size)
        }
    }
}

/** One row for each slice, which a touch selects. The list goes to a slice that the user selects in the chart. */
@Composable
internal fun SliceList(
    items: StableList<PieItem>,
    selected: PieItem?,
    onSelect: (PieItem?) -> Unit,
    onPoint: ((DataPoint) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val list = rememberLazyListState()
    val widths = partWidths(items, LIST_PARTS, MaterialTheme.typography.bodyMediumEmphasized)
    LaunchedEffect(selected?.key) {
        val index = items.indexOfFirst { it.key == selected?.key }
        val isVisible = list.layoutInfo.visibleItemsInfo.any { it.index == index }
        if (index >= 0 && !isVisible) list.animateScrollToItem(index)
    }
    LazyColumn(state = list, modifier = modifier) {
        items(items, key = { it.key }) { item ->
            SliceRow(
                item = item,
                isSelected = item.key == selected?.key,
                widths = StableList(widths),
                onSelect = onSelect,
                onPoint = onPoint,
            )
        }
    }
}

// A touch on the row selects the slice, so its links need a button.
@Composable
private fun SliceRow(
    item: PieItem,
    isSelected: Boolean,
    widths: StableList<Dp>,
    onSelect: (PieItem?) -> Unit,
    onPoint: ((DataPoint) -> Unit)?,
) {
    val colors = MaterialTheme.colorScheme
    val point = item.value.point
    LegendRow(
        Modifier
            .beyondEdges(MaterialTheme.spacing.iconGap)
            .clip(MaterialTheme.shapes.small)
            .background(if (isSelected) colors.secondaryContainer else Color.Transparent)
            .selectable(selected = isSelected, onClick = { onSelect(item.takeUnless { isSelected }) })
            .heightIn(min = ROW_HEIGHT)
            .padding(horizontal = MaterialTheme.spacing.iconGap),
    ) {
        SliceName(
            item = item,
            color = if (isSelected) colors.onSecondaryContainer else colors.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        item.texts(LIST_PARTS).zip(widths).forEach { (text, width) ->
            LegendValue(text, Modifier.widthIn(min = width), TextAlign.End)
        }
        if (isSelected && point != null && onPoint != null) {
            IconButton(onClick = { onPoint(point) }) {
                LinkMark(contentDescription = stringResource(R.string.chart_show_links))
            }
        }
    }
}

// The colour of a selected row is wider than the texts, so that these start where all other texts start.
private fun Modifier.beyondEdges(space: Dp) =
    layout { measurable, constraints ->
        val left = space.roundToPx()
        val width = constraints.maxWidth + 2 * left
        val row = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
        layout(width = constraints.maxWidth, height = row.height) { row.placeRelative(x = -left, y = 0) }
    }

@Composable
private fun RowScope.SliceName(
    item: PieItem,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    LegendMark(LegendItem(name = item.value.name, color = item.value.color, isFilled = true))
    LegendText(item.value.name, modifier, color = color)
}

// Each part is a column, so its widest text decides.
@Composable
private fun partWidths(
    items: StableList<PieItem>,
    parts: StableList<Part>,
    style: TextStyle,
): List<Dp> {
    val text = rememberPlotText(style)
    val density = LocalDensity.current
    return remember(items, parts, text) {
        val longest = items.map { it.texts(parts) }
        List(longest.firstOrNull()?.size ?: 0) { part ->
            val texts =
                longest
                    .asSequence()
                    .map { it[part] }
                    .sortedByDescending { it.length }
                    .take(MEASURED_TEXTS)
            with(density) { ceil(texts.maxOf(text::widthOf)).toDp() }
        }
    }
}
