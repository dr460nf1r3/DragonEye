package org.dr460nf1r3.dragoneye.core.chart

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.RefusedExpressions
import org.dr460nf1r3.dragoneye.core.chart.data.panelFields
import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.chart.math.toWindow
import org.dr460nf1r3.dragoneye.core.chart.panel.CalculatingPanel
import org.dr460nf1r3.dragoneye.core.chart.panel.LogsPanel
import org.dr460nf1r3.dragoneye.core.chart.panel.LogsTablePanel
import org.dr460nf1r3.dragoneye.core.chart.panel.PanelBoundary
import org.dr460nf1r3.dragoneye.core.chart.panel.PanelTile
import org.dr460nf1r3.dragoneye.core.chart.panel.SameObject
import org.dr460nf1r3.dragoneye.core.chart.panel.TextPanel
import org.dr460nf1r3.dragoneye.core.chart.panel.descriptionText
import org.dr460nf1r3.dragoneye.core.chart.panel.heightInList
import org.dr460nf1r3.dragoneye.core.chart.panel.rememberCalculated
import org.dr460nf1r3.dragoneye.core.chart.plot.PlotInput
import org.dr460nf1r3.dragoneye.core.chart.plot.description
import org.dr460nf1r3.dragoneye.core.chart.plot.drawing
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.dashboard.model.LogsTableContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.ui.state.StableList
import org.dr460nf1r3.dragoneye.core.ui.time.deviceZone
import java.time.ZoneId

private val DEFAULT_HEIGHT = 200.dp

/**
 * Draws the content of the [panel] without its title. In a list it has a height of 200 dp, unless the parent sets
 * another one. The time axis shows the [range], or the time of the data without it. Its labels are in the [zone].
 * Only a time series and a state timeline show the [events], which can come after the data. An empty list keeps the
 * space for them, and null is for a chart that cannot have any. With a [touch], the user can open the links of a value,
 * the rows of a table and all of a log line. In a card, a touch belongs to the card.
 */
@Composable
public fun PanelChart(
    panel: Panel,
    data: PanelData,
    modifier: Modifier = Modifier,
    range: TimeRange? = null,
    zone: ZoneId = deviceZone(),
    events: StableList<ChartEvent>? = null,
    touch: PanelTouch? = null,
) {
    val content = panel.content
    val hasOwnHeight = content is PanelContent.Text
    val refused = remember(SameObject(data)) { RefusedExpressions(data.refusedRegexes) }
    Column(modifier.fillMaxWidth().then(if (hasOwnHeight) Modifier else Modifier.heightInList(DEFAULT_HEIGHT))) {
        PanelNotices(data, refused)
        PanelBoundary(
            panel,
            SameObject(data),
            range,
            modifier = Modifier.fillMaxWidth().then(if (hasOwnHeight) Modifier else Modifier.weight(1f)),
        ) {
            PanelBody(
                panel = panel,
                data = data,
                refused = refused,
                range = range,
                zone = zone,
                events = events,
                touch = touch,
            )
        }
    }
}

@Composable
private fun PanelBody(
    panel: Panel,
    data: PanelData,
    refused: RefusedExpressions,
    range: TimeRange?,
    zone: ZoneId,
    events: StableList<ChartEvent>?,
    touch: PanelTouch?,
    modifier: Modifier = Modifier,
) {
    when (val content = panel.content) {
        is PanelContent.Chart -> {
            val input = rememberInput(panel = panel, data = data, refused = refused, range = range, zone = zone)
            if (input == null) {
                CalculatingPanel(modifier)
            } else {
                ChartBody(
                    panel = panel,
                    content = content,
                    data = data,
                    input = input,
                    events = events,
                    touch = touch,
                    modifier = modifier,
                )
            }
        }

        is LogsTableContent -> {
            LogsTablePanel(
                panel = panel,
                content = content,
                data = data,
                refused = refused,
                region = rememberRegion(zone),
                touch = touch,
                modifier = modifier,
            )
        }

        is PanelContent.Text, is PanelContent.Listing, is PanelContent.Diagram, is PanelContent.Unsupported -> {
            OtherBody(
                content = content,
                data = data,
                range = range,
                zone = zone,
                hasDetails = touch != null,
                modifier = modifier,
            )
        }
    }
}

@Composable
internal fun rememberInput(
    panel: Panel,
    data: PanelData,
    refused: RefusedExpressions,
    range: TimeRange?,
    zone: ZoneId,
): PlotInput? {
    val region = rememberRegion(zone)
    val fields =
        rememberCalculated(panel, SameObject(data), region) {
            StableList(panelFields(panel = panel, data = data, region = region, refused = refused))
        }
    return fields?.let { PlotInput(fields = it, window = range?.toWindow(), region = region) }
}

/** What a screen reader says about a chart, or null if its content is text or if there is no result until now. */
@Composable
internal fun spokenText(
    panel: Panel,
    input: PlotInput,
    events: StableList<ChartEvent>?,
): String? {
    val content = panel.content
    return if (content is PanelContent.Plot) {
        content.drawing().description(panel.title, input)
    } else if (content is PanelContent.Table) {
        null
    } else {
        rememberCalculated(panel, input, events) {
            chartDescription(
                panel = panel,
                fields = input.fields,
                region = input.region,
                window = input.window,
                events = events.orEmpty(),
            )
        }?.let { descriptionText(it) }
    }
}

@Composable
private fun OtherBody(
    content: PanelContent,
    data: PanelData,
    range: TimeRange?,
    zone: ZoneId,
    hasDetails: Boolean,
    modifier: Modifier = Modifier,
) {
    if (content is PanelContent.Text) {
        TextPanel(content.content, content.format, modifier)
    } else if (content is PanelContent.Logs) {
        LogsPanel(
            data = data,
            content = content,
            range = range,
            zone = zone,
            hasDetails = hasDetails,
            modifier = modifier,
        )
    } else if (content is PanelContent.Unsupported) {
        PanelTile(content, modifier)
    }
}

@Composable
internal fun rememberRegion(zone: ZoneId): Region {
    val locale = LocalConfiguration.current.locales[0]
    return remember(locale, zone) { Region(locale, zone) }
}
