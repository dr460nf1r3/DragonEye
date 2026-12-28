package org.dr460nf1r3.dragoneye.feature.dashboards.panel

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RichTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.chart.PanelChart
import org.dr460nf1r3.dragoneye.core.chart.ZoomableChart
import org.dr460nf1r3.dragoneye.core.chart.event.EventActions
import org.dr460nf1r3.dragoneye.core.chart.isZoomable
import org.dr460nf1r3.dragoneye.core.chart.time.text
import org.dr460nf1r3.dragoneye.core.dashboard.isStackWide
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelExpression
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelLogs
import org.dr460nf1r3.dragoneye.core.dashboard.model.toWindow
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.layout.Menu
import org.dr460nf1r3.dragoneye.core.ui.layout.MenuButton
import org.dr460nf1r3.dragoneye.core.ui.layout.OverflowMenu
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorCard
import org.dr460nf1r3.dragoneye.core.ui.state.StableList
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.dashboards.R
import org.dr460nf1r3.dragoneye.feature.dashboards.component.PanelResultView
import org.dr460nf1r3.dragoneye.feature.dashboards.component.SnapshotNotice
import org.dr460nf1r3.dragoneye.feature.dashboards.component.StaleMark
import org.dr460nf1r3.dragoneye.feature.dashboards.component.isStatic
import org.dr460nf1r3.dragoneye.feature.dashboards.component.text
import org.dr460nf1r3.dragoneye.feature.dashboards.event.AnnotationAction
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PanelResult
import org.dr460nf1r3.dragoneye.feature.dashboards.panel.FullScreenPanelAction.ShowLogs
import java.time.Instant
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

@Composable
internal fun FullScreenPanel(
    state: FullScreenPanelState.Content,
    hasActionsBelow: Boolean,
    onAction: (FullScreenPanelAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val margin = MaterialTheme.spacing.screenMargin
    val density = LocalDensity.current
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
            isSnapshot = state.snapshot != null,
            zone = state.zone,
            chart = { LargeChart(state, it, onAction) },
            modifier =
                Modifier.weight(1f).fillMaxWidth().onSizeChanged { size ->
                    val width = with(density) { size.width.toDp() }
                    onAction(FullScreenPanelAction.Measure(pixels = size.width, width = width.value.toInt()))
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

@Composable
private fun PanelStatus(
    state: FullScreenPanelState.Content,
    onAction: (FullScreenPanelAction) -> Unit,
) {
    val problem = state.problem
    if (state.snapshot != null) {
        SnapshotNotice(state.snapshot)
    } else if (problem != null && problem.isStackWide) {
        ErrorCard(
            error = problem,
            onRetry = { onAction(FullScreenPanelAction.Refresh) },
            onSignIn = { onAction(FullScreenPanelAction.SignIn) },
        )
    }
    if (state.viewport != null && !state.panel.isStatic) {
        Text(
            text = state.viewport.toWindow().text(state.zone),
            style = MaterialTheme.typography.titleSmallEmphasized,
            color = MaterialTheme.colorScheme.secondary,
        )
    }
    StaleMark(state.result, state.zone)
}

@Composable
private fun LargeChart(
    state: FullScreenPanelState.Content,
    result: PanelResult,
    onAction: (FullScreenPanelAction) -> Unit,
) {
    val events = StableList(state.events)
    val data = result.answer?.data ?: PanelData(frames = emptyList(), errors = emptyMap())
    if (state.panel.content.isZoomable && state.viewport != null) {
        ZoomableChart(
            panel = state.panel,
            data = data,
            viewport = state.viewport,
            onViewportChange = { onAction(FullScreenPanelAction.Zoom(it)) },
            zone = state.zone,
            events = events,
            eventActions =
                eventActions(state.isAddingAllowed) { onAction(FullScreenPanelAction.Annotate(it)) },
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
            hasDetails = true,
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

@Composable
private fun RowScope.ZoomActions(
    state: FullScreenPanelState.Content,
    onAction: (FullScreenPanelAction) -> Unit,
) {
    if (state.isZoomed) {
        OutlinedButton(onClick = { onAction(FullScreenPanelAction.ResetZoom) }) {
            Icon(painterResource(R.drawable.dashboards_reset_zoom), contentDescription = null)
            Text(
                stringResource(R.string.dashboards_reset_zoom),
                Modifier.padding(start = MaterialTheme.spacing.iconGap),
            )
        }
    }
    if (state.isRangeApplicable) {
        Button(onClick = {
            onAction(FullScreenPanelAction.ApplyRange)
        }) { Text(stringResource(R.string.dashboards_apply_range)) }
    }
}

@Composable
internal fun RowScope.PanelBarActions(
    state: FullScreenPanelState.Content,
    hasZoomActions: Boolean,
    onAction: (FullScreenPanelAction) -> Unit,
) {
    if (hasZoomActions) {
        Row(horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap)) {
            ZoomActions(state, onAction)
        }
    }
    state.panel.description
        ?.takeIf { it.isNotBlank() }
        ?.let { DescriptionButton(it) }
    ConsoleButton(state, onOpen = { onAction(FullScreenPanelAction.OpenQuery(it)) })
    if (!state.panel.isStatic) RefreshButton(onRefresh = { onAction(FullScreenPanelAction.Refresh) })
    if (state.logs.isNotEmpty()) {
        OverflowMenu(
            Menu(state.logs.map { Menu.Entry(it.label(state.logs.size), onClick = { onAction(ShowLogs(it)) }) }),
        )
    }
}

@Composable
@ReadOnlyComposable
private fun PanelLogs.label(count: Int): String =
    if (this is PanelLogs.Lines && count > 1) {
        stringResource(R.string.dashboards_show_logs_of, refId)
    } else {
        stringResource(R.string.dashboards_show_logs)
    }

@Composable
private fun RefreshButton(onRefresh: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    IconButton(onClick = {
        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        onRefresh()
    }) {
        Icon(
            painter = painterResource(R.drawable.dashboards_refresh),
            contentDescription = stringResource(R.string.dashboards_refresh),
        )
    }
}

@Composable
private fun ConsoleButton(
    state: FullScreenPanelState.Content,
    onOpen: (PanelExpression) -> Unit,
) {
    val description = stringResource(R.string.dashboards_console)
    val only = state.queries.singleOrNull()
    if (only != null) {
        IconButton(onClick = { onOpen(only) }) {
            Icon(painterResource(Icons.drawable.ui_query), description)
        }
    } else if (state.queries.isNotEmpty()) {
        MenuButton(
            icon = Icons.drawable.ui_query,
            description = description,
            menu =
                Menu(
                    state.queries.map { query ->
                        val label = stringResource(R.string.dashboards_name_and_value, query.refId, query.expression)
                        Menu.Entry(label, onClick = { onOpen(query) })
                    },
                ),
        )
    }
}

@Composable
private fun DescriptionButton(description: String) {
    val tooltip = rememberTooltipState(isPersistent = true)
    val scope = rememberCoroutineScope()
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Below),
        tooltip = { RichTooltip { Text(description) } },
        state = tooltip,
    ) {
        IconButton(onClick = { scope.launch { tooltip.show() } }) {
            Icon(
                painter = painterResource(R.drawable.dashboards_info),
                contentDescription = stringResource(R.string.dashboards_description),
            )
        }
    }
}
