package org.dr460nf1r3.dragoneye.core.chart

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.chart.data.ReducedValue
import org.dr460nf1r3.dragoneye.core.chart.data.TimelineModel
import org.dr460nf1r3.dragoneye.core.chart.data.panelFields
import org.dr460nf1r3.dragoneye.core.chart.data.reducedValues
import org.dr460nf1r3.dragoneye.core.chart.data.style
import org.dr460nf1r3.dragoneye.core.chart.data.timeSeriesModel
import org.dr460nf1r3.dragoneye.core.chart.data.timelineModel
import org.dr460nf1r3.dragoneye.core.chart.event.rememberMarks
import org.dr460nf1r3.dragoneye.core.chart.panel.BarGaugePanel
import org.dr460nf1r3.dragoneye.core.chart.panel.Calculated
import org.dr460nf1r3.dragoneye.core.chart.panel.GaugePanel
import org.dr460nf1r3.dragoneye.core.chart.panel.PanelMessage
import org.dr460nf1r3.dragoneye.core.chart.panel.SameObject
import org.dr460nf1r3.dragoneye.core.chart.panel.StatPanel
import org.dr460nf1r3.dragoneye.core.chart.panel.StateTimelinePanel
import org.dr460nf1r3.dragoneye.core.chart.panel.TablePanel
import org.dr460nf1r3.dragoneye.core.chart.panel.TableView
import org.dr460nf1r3.dragoneye.core.chart.panel.TimeSeriesPanel
import org.dr460nf1r3.dragoneye.core.chart.panel.describedAs
import org.dr460nf1r3.dragoneye.core.chart.panel.feltChanges
import org.dr460nf1r3.dragoneye.core.chart.panel.legendItems
import org.dr460nf1r3.dragoneye.core.chart.panel.pageFor
import org.dr460nf1r3.dragoneye.core.chart.plot.PlotInput
import org.dr460nf1r3.dragoneye.core.chart.plot.drawing
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.ReduceOptions
import org.dr460nf1r3.dragoneye.core.ui.share.isInPicture
import org.dr460nf1r3.dragoneye.core.ui.state.StableList

/** The drawing of a type with a chart. Its description replaces the marks for a screen reader. */
@Composable
internal fun ChartBody(
    panel: Panel,
    content: PanelContent.Chart,
    data: PanelData,
    input: PlotInput,
    events: StableList<ChartEvent>?,
    touch: PanelTouch?,
    modifier: Modifier = Modifier,
) {
    val spoken = spokenText(panel, input, events)
    val described = if (spoken == null) modifier else modifier.describedAs(spoken)
    val shown = ShownInput(input, touch, spoken)
    when (content) {
        is PanelContent.TimeSeries -> {
            TimeSeriesBody(input = input, content = content, events = events, modifier = described)
        }

        is PanelContent.StateTimeline -> {
            TimelineBody(input = input, content = content, events = events, modifier = described)
        }

        is PanelContent.Stat -> {
            Values(shown, content.reduce, modifier) { values, inner ->
                StatPanel(
                    values = values,
                    content = content,
                    window = input.window,
                    onPoint = touch?.onPoint,
                    modifier = inner,
                )
            }
        }

        is PanelContent.Gauge -> {
            Values(shown, content.reduce, modifier) { values, inner ->
                GaugePanel(
                    values = values,
                    content = content,
                    window = input.window,
                    onPoint = touch?.onPoint,
                    modifier = inner,
                )
            }
        }

        is PanelContent.BarGauge -> {
            Values(shown, content.reduce, modifier) { values, inner ->
                BarGaugePanel(values = values, content = content, onPoint = touch?.onPoint, modifier = inner)
            }
        }

        is PanelContent.Table -> {
            val view =
                remember(panel, SameObject(data), input, touch) {
                    TableView(window = input.window, touch = touch) { tables ->
                        StableList(panelFields(panel, data.copy(frames = tables), input.region))
                    }
                }
            TablePanel(fields = input.fields, content = content, view = view, modifier = modifier)
        }

        is PanelContent.Plot -> {
            content.drawing().Small(input, described)
        }
    }
}

@Composable
private fun TimeSeriesBody(
    input: PlotInput,
    content: PanelContent.TimeSeries,
    events: StableList<ChartEvent>?,
    modifier: Modifier = Modifier,
) {
    Calculated(
        input,
        content,
        calculate = {
            val model = timeSeriesModel(input.fields, input.window)
            model to legendItems(model.series, content.legend.calculations)
        },
        modifier = modifier,
    ) { (model, legend) ->
        TimeSeriesPanel(
            model = model,
            marks = rememberMarks(events, model.window),
            legend = legend,
            content = content,
            region = input.region,
        )
    }
}

@Composable
private fun TimelineBody(
    input: PlotInput,
    content: PanelContent.StateTimeline,
    events: StableList<ChartEvent>?,
    modifier: Modifier = Modifier,
) {
    val isPicture = isInPicture
    Calculated(
        input,
        content,
        calculate = {
            timelineModel(input, content).pageFor(
                isPicture = isPicture,
                rowsPerPage = content.rowsPerPage,
                legend = content.legend,
                region = input.region,
            )
        },
        modifier = modifier,
    ) { page ->
        StateTimelinePanel(
            page = page,
            style = content.style,
            region = input.region,
            marks = rememberMarks(events, page.model.window),
        )
    }
}

internal fun timelineModel(
    input: PlotInput,
    content: PanelContent.StateTimeline,
): TimelineModel =
    timelineModel(
        fields = input.fields,
        window = input.window,
        isMergingEqualValues = content.isMergingEqualValues,
        region = input.region,
    )

/** The [description] is for all values together. */
@Immutable
internal data class ShownInput(
    val input: PlotInput,
    val touch: PanelTouch?,
    val description: String?,
)

/** One text describes all values, unless the user can open one of them. The [empty] content is for none. */
@Composable
internal fun Values(
    shown: ShownInput,
    reduce: ReduceOptions,
    modifier: Modifier = Modifier,
    empty: @Composable (Modifier) -> Unit = { PanelMessage(stringResource(R.string.chart_no_data), it) },
    content: @Composable (values: StableList<ReducedValue>, modifier: Modifier) -> Unit,
) {
    Calculated(
        shown.input.fields,
        reduce,
        calculate = { StableList(reducedValues(shown.input.fields, reduce)) },
        modifier = modifier,
    ) { values ->
        val isOpenable = shown.touch != null && values.any { it.point != null }
        val said = shown.description?.takeIf { !isOpenable }
        val felt = (if (said == null) Modifier else Modifier.describedAs(said)).feltChanges(values)
        if (values.isEmpty()) empty(felt) else content(values, felt)
    }
}
