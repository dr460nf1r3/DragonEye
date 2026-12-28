package org.dr460nf1r3.dragoneye.core.chart

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.PanelField
import org.dr460nf1r3.dragoneye.core.chart.data.ReducedValue
import org.dr460nf1r3.dragoneye.core.chart.data.TimelineModel
import org.dr460nf1r3.dragoneye.core.chart.data.panelFields
import org.dr460nf1r3.dragoneye.core.chart.data.reducedValues
import org.dr460nf1r3.dragoneye.core.chart.data.timeSeriesModel
import org.dr460nf1r3.dragoneye.core.chart.data.timelineModel
import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.chart.math.toWindow
import org.dr460nf1r3.dragoneye.core.chart.panel.BarGaugePanel
import org.dr460nf1r3.dragoneye.core.chart.panel.GaugePanel
import org.dr460nf1r3.dragoneye.core.chart.panel.PanelMessage
import org.dr460nf1r3.dragoneye.core.chart.panel.PanelNotice
import org.dr460nf1r3.dragoneye.core.chart.panel.PanelTile
import org.dr460nf1r3.dragoneye.core.chart.panel.StableList
import org.dr460nf1r3.dragoneye.core.chart.panel.StatPanel
import org.dr460nf1r3.dragoneye.core.chart.panel.StateTimelinePanel
import org.dr460nf1r3.dragoneye.core.chart.panel.TablePanel
import org.dr460nf1r3.dragoneye.core.chart.panel.TableView
import org.dr460nf1r3.dragoneye.core.chart.panel.TextPanel
import org.dr460nf1r3.dragoneye.core.chart.panel.TimeSeriesPanel
import org.dr460nf1r3.dragoneye.core.chart.panel.describedAs
import org.dr460nf1r3.dragoneye.core.chart.panel.descriptionText
import org.dr460nf1r3.dragoneye.core.chart.panel.feltChanges
import org.dr460nf1r3.dragoneye.core.chart.panel.heightInList
import org.dr460nf1r3.dragoneye.core.chart.plot.PlotInput
import org.dr460nf1r3.dragoneye.core.chart.plot.description
import org.dr460nf1r3.dragoneye.core.chart.plot.drawing
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.time.deviceZone
import java.time.ZoneId

private val DEFAULT_HEIGHT = 200.dp

/**
 * Draws the content of the [panel] without its title. In a list it has a height of 200 dp, unless the parent sets
 * another one. The time axis shows the [range], or the time of the data without it. Its labels are in the [zone]. If it
 * [isLarge], the user can open the rows of a table.
 */
@Composable
public fun PanelChart(
    panel: Panel,
    data: PanelData,
    modifier: Modifier = Modifier,
    range: TimeRange? = null,
    zone: ZoneId = deviceZone(),
    isLarge: Boolean = false,
) {
    val content = panel.content
    val hasOwnHeight = content is PanelContent.Text
    Column(modifier.fillMaxWidth().then(if (hasOwnHeight) Modifier else Modifier.heightInList(DEFAULT_HEIGHT))) {
        PanelNotices(data)
        PanelBody(
            panel = panel,
            data = data,
            range = range,
            zone = zone,
            isLarge = isLarge,
            modifier = Modifier.fillMaxWidth().then(if (hasOwnHeight) Modifier else Modifier.weight(1f)),
        )
    }
}

@Composable
internal fun PanelNotices(
    data: PanelData,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        if (data.unsupportedTransformations.isNotEmpty()) {
            PanelNotice(
                stringResource(R.string.chart_transformations, data.unsupportedTransformations.joinToString()),
                Severity.INFO,
            )
        }
        data.errors.forEach { (refId, message) ->
            PanelNotice(stringResource(R.string.chart_query_failed, refId, message), Severity.CRITICAL)
        }
    }
}

@Composable
private fun PanelBody(
    panel: Panel,
    data: PanelData,
    range: TimeRange?,
    zone: ZoneId,
    isLarge: Boolean,
    modifier: Modifier = Modifier,
) {
    val region = rememberRegion(zone)
    val fields = remember(panel, data, region) { StableList(panelFields(panel, data, region)) }
    val window = range?.toWindow()
    val text =
        descriptionText(
            remember(panel, data, region, window) {
                chartDescription(panel = panel, data = data, region = region, window = window)
            },
        )
    val described = modifier.describedAs(text)
    when (val content = panel.content) {
        is PanelContent.TimeSeries -> {
            TimeSeriesPanel(
                model = remember(fields, window) { timeSeriesModel(fields, window) },
                content = content,
                region = region,
                modifier = described,
            )
        }

        is PanelContent.StateTimeline -> {
            TimelineBody(fields = fields, content = content, window = window, region = region, modifier = described)
        }

        is PanelContent.Stat -> {
            Values(remember(fields) { StableList(reducedValues(fields, content.reduce)) }, described) { values, inner ->
                StatPanel(values = values, content = content, window = window, modifier = inner)
            }
        }

        is PanelContent.Gauge -> {
            Values(remember(fields) { StableList(reducedValues(fields, content.reduce)) }, described) { values, inner ->
                GaugePanel(values = values, content = content, window = window, modifier = inner)
            }
        }

        is PanelContent.BarGauge -> {
            Values(remember(fields) { StableList(reducedValues(fields, content.reduce)) }, described) { values, inner ->
                BarGaugePanel(values, content, inner)
            }
        }

        is PanelContent.Table -> {
            val view =
                remember(panel, data, region, window, isLarge) {
                    TableView(window = window, isLarge = isLarge) { tables ->
                        StableList(panelFields(panel, data.copy(frames = tables), region))
                    }
                }
            TablePanel(fields = fields, content = content, view = view, modifier = modifier)
        }

        is PanelContent.Text -> {
            TextPanel(content.content, content.format, modifier)
        }

        is PanelContent.Plot -> {
            val input = PlotInput(fields, window, region)
            val spoken = content.drawing().description(panel.title, input)
            content.drawing().Small(input, if (spoken == null) modifier else modifier.describedAs(spoken))
        }

        is PanelContent.Diagram, is PanelContent.Listing, is PanelContent.Unsupported -> {
            if (content is PanelContent.Tile) PanelTile(content, modifier)
        }
    }
}

@Composable
private fun TimelineBody(
    fields: StableList<PanelField>,
    content: PanelContent.StateTimeline,
    window: LongRange?,
    region: Region,
    modifier: Modifier = Modifier,
) {
    val model = rememberTimeline(fields = fields, content = content, window = window, region = region)
    StateTimelinePanel(model = model, content = content, region = region, modifier = modifier)
}

@Composable
internal fun rememberTimeline(
    fields: StableList<PanelField>,
    content: PanelContent.StateTimeline,
    window: LongRange?,
    region: Region,
): TimelineModel {
    val isMerging = content.isMergingEqualValues
    return remember(fields, window, isMerging, region) {
        timelineModel(fields = fields, window = window, isMergingEqualValues = isMerging, region = region)
    }
}

@Composable
private fun Values(
    values: StableList<ReducedValue>,
    modifier: Modifier = Modifier,
    content: @Composable (values: StableList<ReducedValue>, modifier: Modifier) -> Unit,
) {
    val felt = modifier.feltChanges(values)
    if (values.isEmpty()) PanelMessage(stringResource(R.string.chart_no_data), felt) else content(values, felt)
}

@Composable
internal fun rememberRegion(zone: ZoneId): Region {
    val locale = LocalConfiguration.current.locales[0]
    return remember(locale, zone) { Region(locale, zone) }
}
