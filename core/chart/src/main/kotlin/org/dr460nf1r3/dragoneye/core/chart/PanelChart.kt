package org.dr460nf1r3.dragoneye.core.chart

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.PanelField
import org.dr460nf1r3.dragoneye.core.chart.data.TimelineModel
import org.dr460nf1r3.dragoneye.core.chart.data.panelFields
import org.dr460nf1r3.dragoneye.core.chart.data.reducedValues
import org.dr460nf1r3.dragoneye.core.chart.data.timeSeriesModel
import org.dr460nf1r3.dragoneye.core.chart.data.timelineModel
import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.chart.math.toWindow
import org.dr460nf1r3.dragoneye.core.chart.panel.BarGaugePanel
import org.dr460nf1r3.dragoneye.core.chart.panel.GaugePanel
import org.dr460nf1r3.dragoneye.core.chart.panel.LogsPanel
import org.dr460nf1r3.dragoneye.core.chart.panel.PanelMessage
import org.dr460nf1r3.dragoneye.core.chart.panel.PanelNotice
import org.dr460nf1r3.dragoneye.core.chart.panel.StatPanel
import org.dr460nf1r3.dragoneye.core.chart.panel.StateTimelinePanel
import org.dr460nf1r3.dragoneye.core.chart.panel.TablePanel
import org.dr460nf1r3.dragoneye.core.chart.panel.TextPanel
import org.dr460nf1r3.dragoneye.core.chart.panel.TimeSeriesPanel
import org.dr460nf1r3.dragoneye.core.chart.panel.describedAs
import org.dr460nf1r3.dragoneye.core.chart.panel.descriptionText
import org.dr460nf1r3.dragoneye.core.chart.panel.feltChanges
import org.dr460nf1r3.dragoneye.core.chart.panel.heightInList
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataPoint
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Unsupported.Reason
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.ReduceOptions
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.ui.layout.StableList
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.time.deviceZone
import java.time.ZoneId

private val DEFAULT_HEIGHT = 200.dp

/**
 * Draws the content of the [panel] without its title. In a list it has a height of 200 dp, unless the parent sets
 * another one. The time axis shows the [range], or the time of the data without it. Its labels are in the [zone].
 * With [onPoint], a touch on a value that has links gives its place, and a touch on a log line opens all of it. In a
 * card, a touch belongs to the card.
 */
@Composable
public fun PanelChart(
    panel: Panel,
    data: PanelData,
    modifier: Modifier = Modifier,
    range: TimeRange? = null,
    zone: ZoneId = deviceZone(),
    onPoint: ((DataPoint) -> Unit)? = null,
) {
    val content = panel.content
    val hasOwnHeight = content is PanelContent.Text
    Column(modifier.fillMaxWidth().then(if (hasOwnHeight) Modifier else Modifier.heightInList(DEFAULT_HEIGHT))) {
        PanelNotices(panel, data)
        PanelBody(
            panel = panel,
            data = data,
            range = range,
            zone = zone,
            onPoint = onPoint,
            modifier = Modifier.fillMaxWidth().then(if (hasOwnHeight) Modifier else Modifier.weight(1f)),
        )
    }
}

@Composable
internal fun PanelNotices(
    panel: Panel,
    data: PanelData,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        if (panel.hasTransformations) PanelNotice(stringResource(R.string.chart_transformations), Severity.INFO)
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
    onPoint: ((DataPoint) -> Unit)?,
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

        is PanelContent.Stat,
        is PanelContent.Gauge,
        is PanelContent.BarGauge,
        -> {
            ReducedPanel(
                fields = fields,
                content = content,
                description = text,
                window = window,
                onPoint = onPoint,
                modifier = modifier,
            )
        }

        is PanelContent.Table -> {
            TablePanel(fields = fields, content = content, onPoint = onPoint, modifier = modifier)
        }

        is PanelContent.Text -> {
            TextPanel(content.content, content.format, modifier)
        }

        is PanelContent.Logs -> {
            LogsPanel(
                data = data,
                content = content,
                range = range,
                zone = zone,
                hasDetails = onPoint != null,
                modifier = modifier,
            )
        }

        is PanelContent.Unsupported -> {
            PanelMessage(unsupportedText(content), modifier)
        }
    }
}

@Composable
@ReadOnlyComposable
private fun unsupportedText(content: PanelContent.Unsupported): String =
    when (content.reason) {
        Reason.TYPE -> stringResource(R.string.chart_unsupported, content.typeName)
        Reason.LOG_SOURCE -> stringResource(R.string.chart_unsupported_log_source)
        Reason.NO_LOKI -> stringResource(R.string.chart_no_loki)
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

// One text describes all values, unless the user can open one of them.
@Composable
private fun ReducedPanel(
    fields: StableList<PanelField>,
    content: PanelContent,
    description: String,
    window: LongRange?,
    onPoint: ((DataPoint) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val values =
        remember(fields, content) { StableList(content.reduceOptions?.let { reducedValues(fields, it) }.orEmpty()) }
    val isOpenable = onPoint != null && values.any { it.point != null }
    val felt = (if (isOpenable) modifier else modifier.describedAs(description)).feltChanges(values)
    if (values.isEmpty()) {
        PanelMessage(stringResource(R.string.chart_no_data), felt)
    } else if (content is PanelContent.Stat) {
        StatPanel(values = values, content = content, window = window, onPoint = onPoint, modifier = felt)
    } else if (content is PanelContent.Gauge) {
        GaugePanel(values = values, content = content, window = window, onPoint = onPoint, modifier = felt)
    } else if (content is PanelContent.BarGauge) {
        BarGaugePanel(values = values, content = content, onPoint = onPoint, modifier = felt)
    }
}

private val PanelContent.reduceOptions: ReduceOptions?
    get() =
        when (this) {
            is PanelContent.Stat -> {
                reduce
            }

            is PanelContent.Gauge -> {
                reduce
            }

            is PanelContent.BarGauge -> {
                reduce
            }

            is PanelContent.TimeSeries,
            is PanelContent.StateTimeline,
            is PanelContent.Table,
            is PanelContent.Text,
            is PanelContent.Logs,
            is PanelContent.Unsupported,
            -> {
                null
            }
        }

@Composable
internal fun rememberRegion(zone: ZoneId): Region {
    val locale = LocalConfiguration.current.locales[0]
    return remember(locale, zone) { Region(locale, zone) }
}
