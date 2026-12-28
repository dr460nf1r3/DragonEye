package org.dr460nf1r3.dragoneye.feature.dashboards.panel

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.chart.PanelChart
import org.dr460nf1r3.dragoneye.core.chart.PanelTouch
import org.dr460nf1r3.dragoneye.core.chart.ZoomableChart
import org.dr460nf1r3.dragoneye.core.chart.event.EventActions
import org.dr460nf1r3.dragoneye.core.chart.isZoomable
import org.dr460nf1r3.dragoneye.core.chart.panel.PanelTile
import org.dr460nf1r3.dragoneye.core.chart.time.text
import org.dr460nf1r3.dragoneye.core.dashboard.isStackWide
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataPoint
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.isList
import org.dr460nf1r3.dragoneye.core.dashboard.model.toWindow
import org.dr460nf1r3.dragoneye.core.diagram.DiagramInput
import org.dr460nf1r3.dragoneye.core.diagram.LargePanelDiagram
import org.dr460nf1r3.dragoneye.core.diagram.PanelFiles
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorCard
import org.dr460nf1r3.dragoneye.core.ui.state.StableList
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.dashboards.R
import org.dr460nf1r3.dragoneye.feature.dashboards.component.NO_DATA
import org.dr460nf1r3.dragoneye.feature.dashboards.component.PanelResultView
import org.dr460nf1r3.dragoneye.feature.dashboards.component.SnapshotNotice
import org.dr460nf1r3.dragoneye.feature.dashboards.component.StaleMark
import org.dr460nf1r3.dragoneye.feature.dashboards.component.UnfilteredMark
import org.dr460nf1r3.dragoneye.feature.dashboards.component.isDiagram
import org.dr460nf1r3.dragoneye.feature.dashboards.component.isStatic
import org.dr460nf1r3.dragoneye.feature.dashboards.component.onSpaceChanged
import org.dr460nf1r3.dragoneye.feature.dashboards.component.text
import org.dr460nf1r3.dragoneye.feature.dashboards.event.AnnotationAction
import org.dr460nf1r3.dragoneye.feature.dashboards.link.LinkChips
import org.dr460nf1r3.dragoneye.feature.dashboards.listing.ListingAction
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PanelResult
import java.time.Instant
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

@Composable
internal fun FullScreenPanel(
    state: FullScreenPanelState.Content,
    files: PanelFiles,
    hasActionsBelow: Boolean,
    onAction: (FullScreenPanelAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val margin = MaterialTheme.spacing.screenMargin
    Column(
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap),
        modifier =
            modifier
                .padding(start = margin, top = MaterialTheme.spacing.contentTop, end = margin, bottom = margin),
    ) {
        PanelStatus(state, onAction)
        PanelResultView(
            panel = state.panel,
            result = state.result,
            isErrorAbove = state.stackProblem != null,
            isSnapshot = state.snapshot != null,
            zone = state.zone,
            isLarge = true,
            onUseList = { onAction(it.toPanelAction()) },
            chart = { PanelDrawing(state = state, result = it, files = files, onAction = onAction) },
            modifier =
                Modifier.weight(1f).fillMaxWidth().onSpaceChanged(state.panel.content) { samples, width ->
                    onAction(FullScreenPanelAction.Measure(samples = samples, width = width))
                },
        )
        if (hasActionsBelow && state.isZoomed) {
            ChipRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.chipGap, Alignment.End),
            ) {
                ZoomActions(state, onAction)
            }
        }
    }
}

private fun ListingAction.toPanelAction(): FullScreenPanelAction =
    when (this) {
        is ListingAction.OpenLink -> FullScreenPanelAction.OpenLink(link)
        is ListingAction.PermitFeed -> FullScreenPanelAction.PermitFeed(host)
        is ListingAction.Leave -> FullScreenPanelAction.UseList(this)
    }

// An error of the whole server is above the panel, and not in it too.
private val FullScreenPanelState.Content.stackProblem: StackError?
    get() = problem?.takeIf { it.isStackWide && snapshot == null }

@Composable
private fun PanelStatus(
    state: FullScreenPanelState.Content,
    onAction: (FullScreenPanelAction) -> Unit,
) {
    state.snapshot?.let { SnapshotNotice(it) }
    state.stackProblem?.let { problem ->
        ErrorCard(
            error = problem,
            onRetry = { onAction(FullScreenPanelAction.Refresh) },
            onSignIn = { onAction(FullScreenPanelAction.SignIn) },
        )
    }
    if (state.viewport != null && !state.panel.isStatic && !state.panel.content.isList) {
        Text(
            text = state.viewport.toWindow().text(state.zone),
            style = MaterialTheme.typography.titleSmallEmphasized,
            color = MaterialTheme.colorScheme.secondary,
        )
    }
    StaleMark(state.result, state.zone)
    UnfilteredMark(state.result, hasDetails = true)
    if (state.links.isNotEmpty()) {
        LinkChips(
            links = StableList(state.links),
            onOpen = { onAction(FullScreenPanelAction.OpenLink(it)) },
            contentPadding = PaddingValues(),
        )
    }
}

@Composable
private fun PanelDrawing(
    state: FullScreenPanelState.Content,
    result: PanelResult,
    files: PanelFiles,
    onAction: (FullScreenPanelAction) -> Unit,
) {
    val tile = state.panel.content as? PanelContent.Tile
    if (tile == null) {
        LargeChart(state = state, result = result, files = files, onAction = onAction)
    } else {
        PanelTile(tile) {
            state.address?.let { address ->
                BrowserButton(onClick = { onAction(FullScreenPanelAction.OpenBrowser(address)) })
            }
        }
    }
}

@Composable
private fun BrowserButton(onClick: () -> Unit) {
    FilledTonalButton(onClick = onClick) {
        Icon(painterResource(Icons.drawable.ui_browser), contentDescription = null)
        Text(
            stringResource(R.string.dashboards_open_in_grafana),
            Modifier.padding(start = MaterialTheme.spacing.iconGap),
        )
    }
}

@Composable
private fun LargeChart(
    state: FullScreenPanelState.Content,
    result: PanelResult,
    files: PanelFiles,
    onAction: (FullScreenPanelAction) -> Unit,
) {
    val onPoint = { point: DataPoint -> onAction(FullScreenPanelAction.ShowPoint(point)) }
    val events = StableList(state.events)
    val data = result.answer?.data ?: NO_DATA
    if (state.panel.isDiagram) {
        LargePanelDiagram(DiagramInput(panel = state.panel, data = data, zone = state.zone, files = files))
    } else if (state.panel.content.isZoomable && state.viewport != null) {
        ZoomableChart(
            panel = state.panel,
            data = data,
            viewport = state.viewport,
            onViewportChange = { onAction(FullScreenPanelAction.Zoom(it)) },
            zone = state.zone,
            events = events,
            eventActions =
                eventActions(state.isAddingAllowed) { onAction(FullScreenPanelAction.Annotate(it)) },
            onPoint = onPoint,
            modifier = Modifier.fillMaxSize(),
        )
    } else {
        PanelChart(
            panel = state.panel,
            data = data,
            modifier = Modifier.fillMaxWidth().heightIn(max = state.panel.content.usefulHeight(data)),
            range = result.answer?.range,
            zone = state.zone,
            events = events,
            touch = PanelTouch(onPoint) { link -> onAction(FullScreenPanelAction.OpenLink(link)) },
        )
    }
}

private fun eventActions(
    isAddingAllowed: Boolean,
    onAction: (AnnotationAction) -> Unit,
): EventActions {
    val add = { start: Instant, end: Instant? -> onAction(AnnotationAction.Add(start, end)) }
    return EventActions(onShow = { onAction(AnnotationAction.Show(it)) }, onAdd = add.takeIf { isAddingAllowed })
}
