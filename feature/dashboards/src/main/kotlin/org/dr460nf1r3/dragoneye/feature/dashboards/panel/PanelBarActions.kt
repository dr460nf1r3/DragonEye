package org.dr460nf1r3.dragoneye.feature.dashboards.panel

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelExpression
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelLogs
import org.dr460nf1r3.dragoneye.core.ui.layout.Menu
import org.dr460nf1r3.dragoneye.core.ui.layout.MenuButton
import org.dr460nf1r3.dragoneye.core.ui.layout.OverflowMenu
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.dashboards.R
import org.dr460nf1r3.dragoneye.feature.dashboards.component.isStatic
import org.dr460nf1r3.dragoneye.feature.dashboards.panel.FullScreenPanelAction.ShowLogs
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

@Composable
internal fun RowScope.ZoomActions(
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
            Menu(
                state.logs.map { logs ->
                    val label = logs.label(state.logs.size)
                    Menu.Entry(label, onClick = { onAction(ShowLogs(logs)) }, icon = Icons.drawable.ui_log)
                },
            ),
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
                        val label = stringResource(Icons.string.ui_name_and_value, query.refId, query.expression)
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
