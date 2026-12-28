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
import org.dr460nf1r3.dragoneye.core.chart.data.PanelField
import org.dr460nf1r3.dragoneye.core.chart.data.cursorStops
import org.dr460nf1r3.dragoneye.core.chart.data.panelFields
import org.dr460nf1r3.dragoneye.core.chart.data.timeSeriesModel
import org.dr460nf1r3.dragoneye.core.chart.draw.PlotFrame
import org.dr460nf1r3.dragoneye.core.chart.event.EventActions
import org.dr460nf1r3.dragoneye.core.chart.event.rememberMarks
import org.dr460nf1r3.dragoneye.core.chart.math.toWindow
import org.dr460nf1r3.dragoneye.core.chart.panel.ChartControl
import org.dr460nf1r3.dragoneye.core.chart.panel.ChartCursor
import org.dr460nf1r3.dragoneye.core.chart.panel.ChartShortcuts
import org.dr460nf1r3.dragoneye.core.chart.panel.ChartView
import org.dr460nf1r3.dragoneye.core.chart.panel.CursorLegend
import org.dr460nf1r3.dragoneye.core.chart.panel.CursorRow
import org.dr460nf1r3.dragoneye.core.chart.panel.EventControl
import org.dr460nf1r3.dragoneye.core.chart.panel.LegendHeading
import org.dr460nf1r3.dragoneye.core.chart.panel.PanelMessage
import org.dr460nf1r3.dragoneye.core.chart.panel.StableList
import org.dr460nf1r3.dragoneye.core.chart.panel.TimeSeriesPlot
import org.dr460nf1r3.dragoneye.core.chart.panel.TimelinePlot
import org.dr460nf1r3.dragoneye.core.chart.panel.chartGestures
import org.dr460nf1r3.dragoneye.core.chart.panel.chartKeys
import org.dr460nf1r3.dragoneye.core.chart.panel.cursorRows
import org.dr460nf1r3.dragoneye.core.chart.panel.descriptionText
import org.dr460nf1r3.dragoneye.core.chart.panel.eventsAt
import org.dr460nf1r3.dragoneye.core.chart.panel.heightAtMost
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.ui.time.deviceZone
import java.time.ZoneId

private const val LEGEND_SHARE = 0.4f

// A few rows would otherwise fill the whole screen.
private val MAX_ROW_HEIGHT = 72.dp

/** Whether the panel has a time axis, so [ZoomableChart] can zoom it. */
public val PanelContent.isZoomable: Boolean
    get() = this is PanelContent.TimeSeries || this is PanelContent.StateTimeline

/**
 * A chart for a whole screen. Two fingers zoom the time axis, and one finger moves it. A tap or a mouse shows the
 * values at one time, and a finger that stays before it moves takes the cursor with it. A chart with the focus has the
 * same on the keyboard. The caller keeps the [viewport] and should load new [data] when it changes. With the
 * [eventActions] a tap on a mark shows its [events], and a hold can add an annotation.
 */
@Composable
public fun ZoomableChart(
    panel: Panel,
    data: PanelData,
    viewport: TimeRange,
    onViewportChange: (TimeRange) -> Unit,
    modifier: Modifier = Modifier,
    zone: ZoneId = deviceZone(),
    events: StableList<ChartEvent> = StableList(emptyList()),
    eventActions: EventActions? = null,
) {
    val region = rememberRegion(zone)
    val fields = remember(panel, data, region) { StableList(panelFields(panel, data, region)) }
    val window = viewport.toWindow()
    val description =
        remember(panel, data, region, window, events) {
            chartDescription(panel = panel, data = data, region = region, window = window, events = events)
        }
    Column(
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap),
        modifier = modifier.fillMaxSize(),
    ) {
        PanelNotices(panel, data)
        ZoomablePlot(
            content = panel.content,
            fields = fields,
            view =
                ChartView(
                    viewport = viewport,
                    onViewportChange = onViewportChange,
                    description = descriptionText(description),
                    region = region,
                    events = events,
                    actions = eventActions,
                ),
        )
    }
}

@Composable
private fun ColumnScope.ZoomablePlot(
    content: PanelContent,
    fields: StableList<PanelField>,
    view: ChartView,
) {
    val window = view.viewport.toWindow()
    val region = view.region
    when (content) {
        is PanelContent.TimeSeries -> {
            val model = remember(fields, window) { timeSeriesModel(fields, window) }
            ChartWithCursor(remember(model) { model.cursorRows() to model.cursorStops() }, view) { cursor, input ->
                TimeSeriesPlot(
                    model = model,
                    region = region,
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    marks = rememberMarks(view.events, model.window),
                    cursor = cursor,
                    input = input,
                )
            }
        }

        is PanelContent.StateTimeline -> {
            val model = rememberTimeline(fields = fields, content = content, window = window, region = region)
            ChartWithCursor(remember(model) { model.cursorRows() to model.cursorStops() }, view) { cursor, input ->
                TimelinePlot(
                    model = model,
                    content = content,
                    region = region,
                    modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                    maxRowHeight = MAX_ROW_HEIGHT,
                    marks = rememberMarks(view.events, model.window),
                    cursor = cursor,
                    input = input,
                )
            }
        }

        is PanelContent.Stat,
        is PanelContent.Gauge,
        is PanelContent.BarGauge,
        is PanelContent.Table,
        is PanelContent.Text,
        is PanelContent.Logs,
        is PanelContent.Unsupported,
        -> {
            PanelMessage(stringResource(R.string.chart_no_data))
        }
    }
}

// How the user operates a chart and the values below it are the same for each type.
@Composable
private fun ColumnScope.ChartWithCursor(
    values: Pair<StableList<CursorRow>, CursorStops>,
    view: ChartView,
    plot: @Composable ColumnScope.(cursor: () -> Long?, input: @Composable (PlotFrame) -> Modifier) -> Unit,
) {
    val (rows, stops) = values
    if (rows.isEmpty()) {
        PanelMessage(stringResource(R.string.chart_no_data), Modifier.weight(1f))
        return
    }
    val control = rememberChartControl(stops, view)
    ChartShortcuts(StableList(control.commands))
    plot({ control.cursor.time }) { frame ->
        Modifier.operatedBy(control, view.description).chartKeys(control).chartGestures(frame, control)
    }
    CursorLegend(
        rows = rows,
        cursor = control.cursor.time,
        region = view.region,
        modifier = Modifier.heightAtMost(LEGEND_SHARE),
        events = remember(view.events, stops, control.cursor.time) { view.eventsAt(control.cursor.time, stops.window) },
        heading = { title -> LegendHeading(control.events, title = title) },
    )
}

@Composable
private fun rememberChartControl(
    stops: CursorStops,
    view: ChartView,
): ChartControl {
    val haptics = LocalHapticFeedback.current
    val currentStops by rememberUpdatedState(stops)
    val currentView by rememberUpdatedState(view)
    return remember(haptics) {
        val cursor = ChartCursor(stops = { currentStops }, haptics = haptics)
        ChartControl(
            viewport = { currentView.viewport },
            onViewportChange = { currentView.onViewportChange(it) },
            cursor = cursor,
            events = EventControl(events = { currentView.events }, actions = { currentView.actions }, cursor = cursor),
        )
    }
}

// The gestures need two fingers or a drag, so a screen reader or a switch has the same as actions.
@Composable
private fun Modifier.operatedBy(
    control: ChartControl,
    description: String,
): Modifier {
    val labels = control.commands.associateWith { stringResource(it.label) }
    return semantics {
        contentDescription = description
        customActions =
            labels.map { (command, label) -> CustomAccessibilityAction(label) { control.perform(command) } }
    }
}
