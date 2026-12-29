package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.ChartWithCursor
import org.dr460nf1r3.dragoneye.core.chart.data.BarChartModel
import org.dr460nf1r3.dragoneye.core.chart.data.CursorStops
import org.dr460nf1r3.dragoneye.core.chart.draw.PlotText
import org.dr460nf1r3.dragoneye.core.chart.draw.VerticalBarLayout
import org.dr460nf1r3.dragoneye.core.chart.draw.isHorizontal
import org.dr460nf1r3.dragoneye.core.chart.draw.neededSpace
import org.dr460nf1r3.dragoneye.core.chart.math.ViewReach
import org.dr460nf1r3.dragoneye.core.dashboard.model.BarChartContent
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

private const val LEGEND_SHARE = 0.4f

// Below this width a bar cannot be seen, so more categories have no use.
private val THINNEST_CATEGORY = 4.dp

/** The bars of a whole screen. The user selects a category, and moves to the others. */
@Composable
internal fun LargeBarChart(
    model: BarChartModel,
    content: BarChartContent,
    view: ChartView,
    modifier: Modifier = Modifier,
) {
    val text = rememberPlotText()
    BoxWithConstraints(modifier) {
        val size = Size(width = constraints.maxWidth.toFloat(), height = constraints.maxHeight.toFloat())
        Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap)) {
            if (remember(model, content, size, text) { model.isHorizontal(content, size, text) }) {
                HorizontalBarsWithValues(
                    model = model,
                    content = content,
                    view = view,
                    modifier = Modifier.weight(1f),
                )
            } else {
                val (window, reach) =
                    remember(model, content, size, text) { model.firstView(content, size, text) }
                val axis =
                    rememberViewAxis(full = window, reach = reach) { model.names.texts[model.places.indexAt(it)] }
                val values = remember(model) { model.cursorRows() to model.stops() }
                ChartWithCursor(values, view.copy(axis = axis)) { cursor, input ->
                    VerticalBars(
                        model = model,
                        content = content,
                        window = axis.window,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        cursor = cursor,
                        input = input,
                    )
                }
                MoreCategories(model, model.names.texts.indices)
            }
        }
    }
}

@Composable
private fun HorizontalBarsWithValues(
    model: BarChartModel,
    content: BarChartContent,
    view: ChartView,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    var category by rememberSaveable(model.names) { mutableStateOf<Int?>(null) }
    val selection =
        BarSelection(category) { chosen ->
            if (chosen != null) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
            category = chosen
        }
    val names = remember(model) { model.places.let { it.window to it.reach } }
    val axis =
        rememberViewAxis(full = names.first, reach = names.second) { model.names.texts[model.places.indexAt(it)] }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap)) {
        HorizontalBars(
            model = model,
            content = content,
            modifier = Modifier.weight(1f).semantics { contentDescription = view.description },
            selection = selection,
        )
        CursorLegend(
            rows = remember(model) { model.cursorRows() },
            cursor = category?.let(model.places::placeOf),
            axis = axis,
            modifier = Modifier.heightAtMost(LEGEND_SHARE),
            onPoint = view.onPoint,
        )
    }
}

private fun BarChartModel.stops() =
    CursorStops(times = List(names.count, places::placeOf), window = places.window, isSnapping = true)

private fun BarChartModel.firstView(
    content: BarChartContent,
    size: Size,
    text: PlotText,
): Pair<LongRange, ViewReach> {
    val width = VerticalBarLayout(this, size, text).area.width
    val space = neededSpace(content = content, text = text, isHorizontal = false, touchSize = TOUCH_SIZE)
    val most = (width / text.pixels(THINNEST_CATEGORY)).toLong().coerceIn(1L..names.count) * places.width
    val window = firstWindow(width / space)
    return window to
        ViewReach(lengths = places.width..maxOf(a = most, b = window.last - window.first), bounds = places.window)
}
