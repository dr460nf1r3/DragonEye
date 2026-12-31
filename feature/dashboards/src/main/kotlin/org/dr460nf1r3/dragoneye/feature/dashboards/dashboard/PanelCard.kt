package org.dr460nf1r3.dragoneye.feature.dashboards.dashboard

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import org.dr460nf1r3.dragoneye.core.chart.NumberCardState
import org.dr460nf1r3.dragoneye.core.chart.NumberPanel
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

/**
 * The [result] is null if the panel was not queried yet. The [absence] says why it stays without one. The card of a
 * [number][isNumber] is low, so its notices are only marks, and a value that needs attention colours all of it.
 */
@Composable
internal fun PanelCard(
    panel: Panel,
    isNumber: Boolean,
    result: PanelResult?,
    absence: PanelAbsence?,
    isOlder: Boolean,
    zone: ZoneId,
    files: PanelFiles,
    events: StableList<ChartEvent>?,
    onOpen: () -> Unit,
    onUseList: (ListingAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val number = remember(isNumber) { if (isNumber) NumberCardState() else null }
    PanelSurface(shape = panel.content.shape(), card = number, onOpen = onOpen, modifier = modifier) { titleColor ->
        CardColumn(gap = MaterialTheme.spacing.lineGap) {
            if (isNumber) {
                NumberHead(panel.title, titleColor) {
                    PanelMarks(result = result, zone = zone, isOlder = isOlder, isShort = true)
                }
            } else {
                if (panel.title.isNotBlank()) PanelTitle(panel.title, titleColor)
                PanelMarks(result = result, zone = zone, isOlder = isOlder, isShort = false)
            }
            Box(Modifier.fillMaxWidth()) {
                PanelResultView(
                    panel = panel,
                    result = result,
                    absence = absence,
                    zone = zone,
                    onUseList = onUseList,
                ) { shown ->
                    PanelPicture(
                        panel = panel,
                        result = shown,
                        zone = zone,
                        files = files,
                        events = events,
                        card = number,
                    )
                }
            }
        }
    }
}

// The content gets the colour of a title.
@Composable
private fun PanelSurface(
    shape: Shape,
    card: NumberCardState?,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (Color) -> Unit,
) {
    val openLabel = stringResource(R.string.dashboards_open_panel)
    val container = card?.container
    val contentColor = animatedColor(container?.onColor ?: MaterialTheme.colorScheme.onSurface)
    Surface(
        onClick = onOpen,
        shape = shape,
        color = animatedColor(container?.color ?: MaterialTheme.colorScheme.surfaceContainerLow),
        contentColor = contentColor,
        modifier = modifier.semantics { onClick(label = openLabel, action = null) },
    ) {
        content(if (container == null) MaterialTheme.colorScheme.onSurfaceVariant else contentColor)
    }
}

@Composable
private fun animatedColor(color: Color): Color {
    val spec = MaterialTheme.motionScheme.defaultEffectsSpec<Color>()
    val shown by animateColorAsState(color, animationSpec = spec, label = "card of a panel")
    return shown
}

@Composable
private fun PanelTitle(
    title: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.semantics { heading() },
    )
}

// The line is there without a title too, so the numbers next to each other start at the same height.
@Composable
private fun NumberHead(
    title: String,
    color: Color,
    content: @Composable () -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.iconGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PanelTitle(title, color, Modifier.weight(1f))
        content()
    }
}

@Composable
private fun PanelMarks(
    result: PanelResult?,
    zone: ZoneId,
    isOlder: Boolean,
    isShort: Boolean,
) {
    StaleMark(result = result, zone = zone, isOlder = isOlder, isShort = isShort)
    UnfilteredMark(result, isShort = isShort)
}

@Composable
private fun PanelPicture(
    panel: Panel,
    result: PanelResult,
    zone: ZoneId,
    files: PanelFiles,
    events: StableList<ChartEvent>?,
    card: NumberCardState?,
) {
    val data = result.answer?.data ?: NO_DATA
    val range = result.answer?.range
    when {
        card != null -> {
            NumberPanel(
                panel = panel,
                data = data,
                card = card,
                modifier = Modifier.fillMaxSize(),
                range = range,
                zone = zone,
            )
        }

        panel.isDiagram -> {
            PanelDiagram(DiagramInput(panel = panel, data = data, zone = zone, files = files))
        }

        else -> {
            PanelChart(panel = panel, data = data, range = range, zone = zone, events = events)
        }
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
