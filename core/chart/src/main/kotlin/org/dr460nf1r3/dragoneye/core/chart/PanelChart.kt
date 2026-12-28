package org.dr460nf1r3.dragoneye.core.chart

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.PanelField
import org.dr460nf1r3.dragoneye.core.chart.data.RefusedExpressions
import org.dr460nf1r3.dragoneye.core.chart.data.panelFields
import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.chart.math.toWindow
import org.dr460nf1r3.dragoneye.core.chart.panel.CalculatingChart
import org.dr460nf1r3.dragoneye.core.chart.panel.LogsPanel
import org.dr460nf1r3.dragoneye.core.chart.panel.PanelNotice
import org.dr460nf1r3.dragoneye.core.chart.panel.PanelTile
import org.dr460nf1r3.dragoneye.core.chart.panel.SameObject
import org.dr460nf1r3.dragoneye.core.chart.panel.StableList
import org.dr460nf1r3.dragoneye.core.chart.panel.TextPanel
import org.dr460nf1r3.dragoneye.core.chart.panel.descriptionText
import org.dr460nf1r3.dragoneye.core.chart.panel.heightInList
import org.dr460nf1r3.dragoneye.core.chart.panel.rememberCalculated
import org.dr460nf1r3.dragoneye.core.chart.panel.size
import org.dr460nf1r3.dragoneye.core.chart.panel.values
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
 * [isLarge], a touch opens the rows of a table or all of a log line. In a card, a touch belongs to the card.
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
    val refused = remember(SameObject(data)) { RefusedExpressions(data.refusedRegexes) }
    Column(modifier.fillMaxWidth().then(if (hasOwnHeight) Modifier else Modifier.heightInList(DEFAULT_HEIGHT))) {
        PanelNotices(data, refused)
        PanelBody(
            panel = panel,
            data = data,
            refused = refused,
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
    refused: RefusedExpressions,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        if (data.unsupportedTransformations.isNotEmpty()) {
            PanelNotice(
                stringResource(R.string.chart_transformations, data.unsupportedTransformations.joinToString()),
                Severity.INFO,
            )
        }
        key(refused) { RegexNotices(refused) }
        data.errors.forEach { (refId, message) ->
            PanelNotice(stringResource(R.string.chart_query_failed, refId, message), Severity.CRITICAL)
        }
    }
}

// The panel below finds some of them in the same composition, which does not start this part again.
@Composable
private fun RegexNotices(refused: RefusedExpressions) {
    val shown by produceState(refused.all, refused) { snapshotFlow { refused.all }.collect { value = it } }
    shown.forEach { regex ->
        val text = if (regex.isSlow) R.string.chart_slow_regex else R.string.chart_unread_regex
        PanelNotice(stringResource(text, regex.expression), Severity.WARNING)
    }
}

@Composable
private fun PanelBody(
    panel: Panel,
    data: PanelData,
    refused: RefusedExpressions,
    range: TimeRange?,
    zone: ZoneId,
    isLarge: Boolean,
    modifier: Modifier = Modifier,
) {
    val window = range?.toWindow()
    when (val content = panel.content) {
        is PanelContent.Chart -> {
            val region = rememberRegion(zone)
            val fields = rememberFields(panel = panel, data = data, region = region, refused = refused)
            if (fields == null) {
                CalculatingChart(modifier)
            } else {
                val input = PlotInput(fields = fields, window = window, region = region)
                ChartBody(
                    panel = panel,
                    content = content,
                    data = data,
                    input = input,
                    isLarge = isLarge,
                    modifier = modifier,
                )
            }
        }

        is PanelContent.Text, is PanelContent.Listing, is PanelContent.Diagram, is PanelContent.Unsupported -> {
            OtherBody(
                content = content,
                data = data,
                range = range,
                zone = zone,
                hasDetails = isLarge,
                modifier = modifier,
            )
        }
    }
}

@Composable
internal fun rememberFields(
    panel: Panel,
    data: PanelData,
    region: Region,
    refused: RefusedExpressions,
): StableList<PanelField>? =
    rememberCalculated(data.size, panel, SameObject(data), region) {
        StableList(panelFields(panel = panel, data = data, region = region, refused = refused))
    }

/** What a screen reader says about a chart, or null if its content is text or if there is no result until now. */
@Composable
internal fun spokenText(
    panel: Panel,
    input: PlotInput,
): String? {
    val content = panel.content
    return if (content is PanelContent.Plot) {
        content.drawing().description(panel.title, input)
    } else if (content is PanelContent.Table) {
        null
    } else {
        rememberCalculated(input.fields.values, panel, input) {
            chartDescription(panel = panel, fields = input.fields, region = input.region, window = input.window)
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
    } else if (content is PanelContent.Tile) {
        PanelTile(content, modifier)
    }
}

@Composable
internal fun rememberRegion(zone: ZoneId): Region {
    val locale = LocalConfiguration.current.locales[0]
    return remember(locale, zone) { Region(locale, zone) }
}
