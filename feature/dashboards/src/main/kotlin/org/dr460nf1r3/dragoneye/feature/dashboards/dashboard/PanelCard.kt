package org.dr460nf1r3.dragoneye.feature.dashboards.dashboard

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import org.dr460nf1r3.dragoneye.core.chart.PanelChart
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.diagram.DiagramInput
import org.dr460nf1r3.dragoneye.core.diagram.PanelDiagram
import org.dr460nf1r3.dragoneye.core.diagram.PanelFiles
import org.dr460nf1r3.dragoneye.core.ui.layout.CardColumn
import org.dr460nf1r3.dragoneye.core.ui.state.StableList
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.dashboards.R
import org.dr460nf1r3.dragoneye.feature.dashboards.component.NO_DATA
import org.dr460nf1r3.dragoneye.feature.dashboards.component.PanelAbsence
import org.dr460nf1r3.dragoneye.feature.dashboards.component.PanelResultView
import org.dr460nf1r3.dragoneye.feature.dashboards.component.StaleMark
import org.dr460nf1r3.dragoneye.feature.dashboards.component.UnfilteredMark
import org.dr460nf1r3.dragoneye.feature.dashboards.component.isDiagram
import org.dr460nf1r3.dragoneye.feature.dashboards.listing.ListingAction
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PanelResult
import java.time.ZoneId

/** The [result] is null if the panel was not queried yet. The [absence] says why it stays without one. */
@Composable
internal fun PanelCard(
    panel: Panel,
    result: PanelResult?,
    absence: PanelAbsence?,
    isOlder: Boolean,
    zone: ZoneId,
    files: PanelFiles,
    events: StableList<ChartEvent>,
    onOpen: () -> Unit,
    onUseList: (ListingAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val openLabel = stringResource(R.string.dashboards_open_panel)
    Surface(
        onClick = onOpen,
        shape = panel.content.shape(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.semantics { onClick(label = openLabel, action = null) },
    ) {
        CardColumn(gap = MaterialTheme.spacing.lineGap) {
            if (panel.title.isNotBlank()) {
                Text(
                    text = panel.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() },
                )
            }
            StaleMark(result, zone, isOlder = isOlder)
            UnfilteredMark(result)
            Box(Modifier.fillMaxWidth()) {
                PanelResultView(
                    panel = panel,
                    result = result,
                    absence = absence,
                    zone = zone,
                    onUseList = onUseList,
                ) { shown ->
                    PanelPicture(panel = panel, result = shown, zone = zone, files = files, events = events)
                }
            }
        }
    }
}

@Composable
private fun PanelPicture(
    panel: Panel,
    result: PanelResult,
    zone: ZoneId,
    files: PanelFiles,
    events: StableList<ChartEvent>,
) {
    val data = result.answer?.data ?: NO_DATA
    if (panel.isDiagram) {
        PanelDiagram(DiagramInput(panel = panel, data = data, zone = zone, files = files))
    } else {
        PanelChart(panel = panel, data = data, range = result.answer?.range, zone = zone, events = events)
    }
}

// The values are the hero of the screen, so they have a rounder shape than the charts.
@Composable
@ReadOnlyComposable
private fun PanelContent.shape(): Shape =
    when (this) {
        is PanelContent.Stat, is PanelContent.Gauge, is PanelContent.BarGauge -> {
            MaterialTheme.shapes.extraLarge
        }

        is PanelContent.Chart,
        is PanelContent.Diagram,
        is PanelContent.Listing,
        is PanelContent.Text,
        is PanelContent.Unsupported,
        -> {
            MaterialTheme.shapes.large
        }
    }
