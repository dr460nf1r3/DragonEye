package org.dr460nf1r3.dragoneye.core.chart.plot

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.chart.LEGEND_SHARE
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.chart.data.CursorStops
import org.dr460nf1r3.dragoneye.core.chart.data.XyChart
import org.dr460nf1r3.dragoneye.core.chart.data.XyPoints
import org.dr460nf1r3.dragoneye.core.chart.data.pointAt
import org.dr460nf1r3.dragoneye.core.chart.data.shownAt
import org.dr460nf1r3.dragoneye.core.chart.data.shownFields
import org.dr460nf1r3.dragoneye.core.chart.draw.XyLayout
import org.dr460nf1r3.dragoneye.core.chart.draw.drawGrid
import org.dr460nf1r3.dragoneye.core.chart.draw.drawPlaceLabels
import org.dr460nf1r3.dragoneye.core.chart.draw.drawSelection
import org.dr460nf1r3.dragoneye.core.chart.draw.drawValueLabels
import org.dr460nf1r3.dragoneye.core.chart.draw.drawXyPoints
import org.dr460nf1r3.dragoneye.core.chart.draw.movedTo
import org.dr460nf1r3.dragoneye.core.chart.draw.xyLayout
import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.chart.operatedBy
import org.dr460nf1r3.dragoneye.core.chart.panel.AxisTitle
import org.dr460nf1r3.dragoneye.core.chart.panel.Calculated
import org.dr460nf1r3.dragoneye.core.chart.panel.CalculatingPanel
import org.dr460nf1r3.dragoneye.core.chart.panel.ChartShortcuts
import org.dr460nf1r3.dragoneye.core.chart.panel.ChartView
import org.dr460nf1r3.dragoneye.core.chart.panel.CursorRow
import org.dr460nf1r3.dragoneye.core.chart.panel.CursorValue
import org.dr460nf1r3.dragoneye.core.chart.panel.CursorValues
import org.dr460nf1r3.dragoneye.core.chart.panel.LegendItem
import org.dr460nf1r3.dragoneye.core.chart.panel.NO_VALUE
import org.dr460nf1r3.dragoneye.core.chart.panel.PlotBox
import org.dr460nf1r3.dragoneye.core.chart.panel.chartGestures
import org.dr460nf1r3.dragoneye.core.chart.panel.chartKeys
import org.dr460nf1r3.dragoneye.core.chart.panel.heightAtMost
import org.dr460nf1r3.dragoneye.core.chart.panel.rememberCalculated
import org.dr460nf1r3.dragoneye.core.chart.panel.rememberViewAxis
import org.dr460nf1r3.dragoneye.core.chart.rememberChartControl
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataPoint
import org.dr460nf1r3.dragoneye.core.ui.state.StableList

/** The cursor of this chart is a point and not a place on the axis, because many points can have the same place. */
@Composable
internal fun ColumnScope.ZoomableXyChart(
    chart: XyChart,
    view: ChartView,
) {
    val axis = rememberViewAxis(full = chart.axis.window, reach = chart.axis.reach) { "" }
    val window = axis.window
    val seen =
        rememberCalculated(chart, window) {
            chart to chart.pointsIn(window).let { CursorStops(it.toList(), it, isSnapping = true) }
        }
    if (seen == null) {
        CalculatingPanel(Modifier.weight(1f))
        return
    }
    val (shown, stops) = seen
    val control =
        rememberChartControl(stops, view.copy(axis = axis)) { index -> shown.ordered[index.toInt()].second.place }
    ChartShortcuts(StableList(control.commands), axis)
    XyPlot(chart = shown, window = window, selected = { control.cursor.time }) { layout ->
        Modifier
            .operatedBy(control, view.copy(axis = axis))
            .chartKeys(control)
            .chartGestures(layout.axes.frame, control, layout::pointAt)
    }
    PointValues(
        chart = shown,
        selected = control.cursor.time,
        onPoint = view.onPoint,
        modifier = Modifier.heightAtMost(LEGEND_SHARE),
    )
}

@Composable
internal fun ColumnScope.XyPlot(
    chart: XyChart,
    window: LongRange,
    selected: () -> Long? = { null },
    input: @Composable (XyLayout) -> Modifier = { Modifier },
) {
    Column(Modifier.weight(1f)) {
        PlotBox(Modifier.fillMaxWidth().weight(1f)) { size, text, colors ->
            val pointColors = remember(chart, colors) { chart.colors.associateWith(colors::colorOf) }
            Calculated(
                chart,
                window,
                size,
                text,
                calculate = { xyLayout(chart = chart, window = window, size = size, text = text) },
            ) { layout ->
                val moved = Modifier.fillMaxSize().movedTo(window, layout.axes.frame)
                Box(
                    Modifier
                        .fillMaxSize()
                        .then(input(layout))
                        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen),
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        drawGrid(layout.axes, colors)
                        drawValueLabels(layout.axes, colors)
                    }
                    Canvas(moved) {
                        drawXyPoints(layout, pointColors)
                        drawPlaceLabels(layout.axes, colors)
                    }
                    Canvas(moved) {
                        selected()?.let(layout.visible::markAt)?.let { drawSelection(it, layout, colors) }
                    }
                }
            }
        }
        chart.axis.title?.let { AxisTitle(it) }
    }
}

// Without a selected point it has the names of all series.
@Composable
private fun PointValues(
    chart: XyChart,
    selected: Long?,
    onPoint: ((DataPoint) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val point = selected?.let { chart.ordered.getOrNull(it.toInt()) }
    val rows =
        remember(chart, point) {
            StableList(point?.run { chart.series[first].rowsOf(second.row) } ?: chart.series.map { it.row() })
        }
    CursorValues(
        title = point?.let { chart.series[it.first].series.name } ?: stringResource(R.string.chart_no_point),
        rows = rows,
        cursor = selected,
        events = StableList(emptyList()),
        modifier = modifier,
        onPoint = onPoint,
    )
}

private fun XyPoints.row(): CursorRow {
    val mark = LegendItem(series.name, markColor)
    return CursorRow(series.name) { CursorValue(NO_VALUE, mark) }
}

private fun XyPoints.rowsOf(row: Int): List<CursorRow> =
    series.shownFields().map { (name, field) ->
        val shown = field.shownAt(row)
        CursorRow(name) { CursorValue(text = shown.text, point = field.pointAt(row, shown)) }
    }
