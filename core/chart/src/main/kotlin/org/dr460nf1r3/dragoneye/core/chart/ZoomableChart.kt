package org.dr460nf1r3.dragoneye.core.chart

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.CursorStops
import org.dr460nf1r3.dragoneye.core.chart.data.RefusedExpressions
import org.dr460nf1r3.dragoneye.core.chart.data.cursorStops
import org.dr460nf1r3.dragoneye.core.chart.data.style
import org.dr460nf1r3.dragoneye.core.chart.data.timeSeriesModel
import org.dr460nf1r3.dragoneye.core.chart.draw.PlotFrame
import org.dr460nf1r3.dragoneye.core.chart.draw.TimePlaceLabels
import org.dr460nf1r3.dragoneye.core.chart.event.EventActions
import org.dr460nf1r3.dragoneye.core.chart.event.rememberMarks
import org.dr460nf1r3.dragoneye.core.chart.math.toTimeRange
import org.dr460nf1r3.dragoneye.core.chart.panel.CalculatingPanel
import org.dr460nf1r3.dragoneye.core.chart.panel.ChartControl
import org.dr460nf1r3.dragoneye.core.chart.panel.ChartCursor
import org.dr460nf1r3.dragoneye.core.chart.panel.ChartShortcuts
import org.dr460nf1r3.dragoneye.core.chart.panel.ChartView
import org.dr460nf1r3.dragoneye.core.chart.panel.CursorHeight
import org.dr460nf1r3.dragoneye.core.chart.panel.CursorLegend
import org.dr460nf1r3.dragoneye.core.chart.panel.CursorRow
import org.dr460nf1r3.dragoneye.core.chart.panel.EventControl
import org.dr460nf1r3.dragoneye.core.chart.panel.LargeTimelinePlot
import org.dr460nf1r3.dragoneye.core.chart.panel.LegendHeading
import org.dr460nf1r3.dragoneye.core.chart.panel.PanelBoundary
import org.dr460nf1r3.dragoneye.core.chart.panel.PanelMessage
import org.dr460nf1r3.dragoneye.core.chart.panel.SameObject
import org.dr460nf1r3.dragoneye.core.chart.panel.TimeSeriesPlot
import org.dr460nf1r3.dragoneye.core.chart.panel.allRows
import org.dr460nf1r3.dragoneye.core.chart.panel.chartGestures
import org.dr460nf1r3.dragoneye.core.chart.panel.chartKeys
import org.dr460nf1r3.dragoneye.core.chart.panel.cursorRows
import org.dr460nf1r3.dragoneye.core.chart.panel.eventsAt
import org.dr460nf1r3.dragoneye.core.chart.panel.heightAtMost
import org.dr460nf1r3.dragoneye.core.chart.panel.labelOn
import org.dr460nf1r3.dragoneye.core.chart.panel.rememberCalculated
import org.dr460nf1r3.dragoneye.core.chart.panel.rememberTimeViewAxis
import org.dr460nf1r3.dragoneye.core.chart.plot.PlotInput
import org.dr460nf1r3.dragoneye.core.chart.plot.description
import org.dr460nf1r3.dragoneye.core.chart.plot.drawing
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataPoint
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.ui.state.StableList
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.ui.time.deviceZone
import java.time.ZoneId

internal const val LEGEND_SHARE = 0.4f

// A few rows would otherwise fill the whole screen.
internal val MAX_ROW_HEIGHT = 72.dp

/** Whether the panel has a time axis, so [ZoomableChart] can zoom it. */
public val PanelContent.isZoomable: Boolean
    get() =
        this is PanelContent.TimeSeries || this is PanelContent.StateTimeline ||
            (this as? PanelContent.Plot)?.run { drawing().isZoomable } == true

/** Whether the panel shows annotations and the states of the alerts, as in Grafana. */
public val PanelContent.hasEvents: Boolean
    get() = this is PanelContent.TimeSeries || this is PanelContent.StateTimeline

/**
 * A chart for a whole screen. Two fingers zoom the time axis, and one finger moves it. A tap or a mouse shows the
 * values at one time, and a finger that stays before it moves takes the cursor with it. A chart with the focus has the
 * same on the keyboard. A touch on a value below the chart that has links gives it to [onPoint]. The caller keeps the
 * [viewport] and should load new [data] when it changes. With the [eventActions] a tap on a mark shows its [events],
 * and a hold can add an annotation. The [events] are null if the chart cannot have any, as in [PanelChart].
 */
@Composable
public fun ZoomableChart(
    panel: Panel,
    data: PanelData,
    viewport: TimeRange,
    onViewportChange: (TimeRange) -> Unit,
    modifier: Modifier = Modifier,
    zone: ZoneId = deviceZone(),
    onPoint: ((DataPoint) -> Unit)? = null,
    events: StableList<ChartEvent>? = null,
    eventActions: EventActions? = null,
) {
    val refused = remember(SameObject(data)) { RefusedExpressions(data.refusedRegexes) }
    Column(
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap),
        modifier = modifier.fillMaxSize(),
    ) {
        PanelNotices(data, refused)
        val region = rememberRegion(zone)
        val axis = rememberTimeViewAxis(viewport, onViewportChange, region)
        PanelBoundary(panel, SameObject(data), axis.window, modifier = Modifier.weight(1f)) {
            val shown = events.takeIf { panel.content.hasEvents }
            LargeBody(panel = panel, data = data, refused = refused, window = axis.window, zone = zone) { input ->
                ChartView(
                    axis = axis,
                    description = spokenText(panel, input, shown) ?: panel.title,
                    region = region,
                    events = shown,
                    actions = eventActions.takeIf { panel.content.hasEvents },
                    onPoint = onPoint,
                )
            }
        }
    }
}

@Composable
private fun LargeBody(
    panel: Panel,
    data: PanelData,
    refused: RefusedExpressions,
    window: LongRange,
    zone: ZoneId,
    view: @Composable (PlotInput) -> ChartView,
) {
    val input = rememberInput(panel = panel, data = data, refused = refused, range = window.toTimeRange(), zone = zone)
    if (input == null) {
        CalculatingPanel()
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap)) {
            ZoomablePlot(content = panel.content, input = input, view = view(input))
        }
    }
}

@Composable
private fun ColumnScope.ZoomablePlot(
    content: PanelContent,
    input: PlotInput,
    view: ChartView,
) {
    when (content) {
        is PanelContent.TimeSeries -> {
            LargeTimeSeries(input, view)
        }

        is PanelContent.StateTimeline -> {
            LargeTimeline(input, content, view)
        }

        is PanelContent.Plot -> {
            with(content.drawing()) { Large(input, view) }
        }

        is PanelContent.Stat,
        is PanelContent.Gauge,
        is PanelContent.BarGauge,
        is PanelContent.Table,
        is PanelContent.Text,
        is PanelContent.Diagram,
        is PanelContent.Listing,
        is PanelContent.Unsupported,
        -> {
            PanelMessage(stringResource(R.string.chart_no_data))
        }
    }
}

@Composable
private fun ColumnScope.LargeTimeSeries(
    input: PlotInput,
    view: ChartView,
) {
    val result =
        rememberCalculated(input) {
            val model = timeSeriesModel(input.fields, input.window)
            model to (model.cursorRows() to model.cursorStops())
        }
    WithCursor(result, view) { model, cursor, gestures ->
        TimeSeriesPlot(
            model = model,
            labels = TimePlaceLabels(input.region),
            modifier = Modifier.fillMaxWidth().weight(1f),
            window = view.axis.window,
            events = rememberMarks(view.events, model.window),
            cursor = cursor,
            input = gestures,
        )
    }
}

@Composable
private fun ColumnScope.LargeTimeline(
    input: PlotInput,
    content: PanelContent.StateTimeline,
    view: ChartView,
) {
    val result =
        rememberCalculated(input, content) {
            val model = timelineModel(input, content)
            model.allRows(input.region) to (model.cursorRows() to model.cursorStops())
        }
    WithCursor(result, view) { page, cursor, gestures ->
        LargeTimelinePlot(
            page = page,
            style = content.style,
            region = input.region,
            modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
            window = view.axis.window,
            marks = rememberMarks(view.events, page.model.window),
            cursor = cursor,
            input = gestures,
        )
    }
}

@Composable
private fun <Model : Any> ColumnScope.WithCursor(
    result: Pair<Model, Pair<StableList<CursorRow>, CursorStops>>?,
    view: ChartView,
    plot: @Composable ColumnScope.(Model, cursor: () -> Long?, input: @Composable (PlotFrame) -> Modifier) -> Unit,
) {
    if (result == null) {
        CalculatingPanel()
    } else {
        val (model, values) = result
        ChartWithCursor(values, view) { cursor, gestures -> plot(model, cursor, gestures) }
    }
}

/**
 * How the user operates a chart, and the values below it. Both are the same for each type of chart. The [height] is for
 * a chart whose values are at a place on both axes.
 */
@Composable
internal fun ColumnScope.ChartWithCursor(
    values: Pair<StableList<CursorRow>, CursorStops>,
    view: ChartView,
    height: CursorHeight = remember { CursorHeight() },
    plot: @Composable ColumnScope.(cursor: () -> Long?, input: @Composable (PlotFrame) -> Modifier) -> Unit,
) {
    val (rows, stops) = values
    if (rows.isEmpty()) {
        PanelMessage(stringResource(R.string.chart_no_data), Modifier.weight(1f))
        return
    }
    val control = rememberChartControl(stops, view, height)
    ChartShortcuts(StableList(control.commands), view.axis)
    plot({ control.cursor.time }) { frame ->
        Modifier.operatedBy(control, view).chartKeys(control).chartGestures(frame, control)
    }
    CursorLegend(
        rows = rows,
        cursor = control.cursor.time,
        axis = view.axis,
        modifier = Modifier.heightAtMost(LEGEND_SHARE),
        events = remember(view.events, stops, control.cursor.time) { view.eventsAt(control.cursor.time, stops.window) },
        heading = { title -> LegendHeading(control.events, title = title) },
        onPoint = view.onPoint,
    )
}

@Composable
internal fun rememberChartControl(
    stops: CursorStops,
    view: ChartView,
    height: CursorHeight = remember { CursorHeight() },
    placeOf: (Long) -> Long = { it },
): ChartControl {
    val haptics = LocalHapticFeedback.current
    val currentStops by rememberUpdatedState(stops)
    val currentView by rememberUpdatedState(view)
    val currentPlaceOf by rememberUpdatedState(placeOf)
    return remember(haptics, height) {
        val cursor = ChartCursor(stops = { currentStops }, haptics = haptics, height = height)
        ChartControl(
            axis = { currentView.axis },
            cursor = cursor,
            events =
                EventControl(
                    events = { currentView.events.orEmpty() },
                    actions = { currentView.actions },
                    cursor = cursor,
                ),
            placeOf = { currentPlaceOf(it) },
        )
    }
}

// The gestures need two fingers or a drag, so a screen reader or a switch has the same as actions.
@Composable
internal fun Modifier.operatedBy(
    control: ChartControl,
    view: ChartView,
): Modifier {
    val labels = control.commands.associateWith { stringResource(it.labelOn(view.axis)) }
    return semantics {
        contentDescription = view.description
        customActions =
            labels.map { (command, label) -> CustomAccessibilityAction(label) { control.perform(command) } }
    }
}
