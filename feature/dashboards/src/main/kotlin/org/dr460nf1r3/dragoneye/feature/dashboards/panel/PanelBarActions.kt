package org.dr460nf1r3.dragoneye.feature.dashboards.panel

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RichTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.dashboard.model.LogsTableContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelExpression
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelLogs
import org.dr460nf1r3.dragoneye.core.ui.button.FirstButton
import org.dr460nf1r3.dragoneye.core.ui.button.SecondButton
import org.dr460nf1r3.dragoneye.core.ui.layout.Menu
import org.dr460nf1r3.dragoneye.core.ui.layout.MenuButton
import org.dr460nf1r3.dragoneye.core.ui.layout.OverflowMenu
import org.dr460nf1r3.dragoneye.feature.dashboards.R
import org.dr460nf1r3.dragoneye.feature.dashboards.component.isStatic
import org.dr460nf1r3.dragoneye.feature.dashboards.panel.FullScreenPanelAction.ShowLogs
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

// The bar must have space for one more action of the whole app.
private const val MOST_ICONS = 2

/** The buttons for the zoom next to each other, where each of them has its own width. */
@Composable
internal fun RowScope.ZoomActions(
    state: FullScreenPanelState.Content,
    onAction: (FullScreenPanelAction) -> Unit,
) {
    if (state.isZoomed) ResetZoomButton(onClick = { onAction(FullScreenPanelAction.ResetZoom) })
    if (state.isRangeApplicable) ApplyRangeButton(onClick = { onAction(FullScreenPanelAction.ApplyRange) })
}

@Composable
internal fun ResetZoomButton(onClick: () -> Unit) {
    SecondButton(stringResource(R.string.dashboards_reset_zoom), onClick, icon = R.drawable.dashboards_reset_zoom)
}

@Composable
internal fun ApplyRangeButton(onClick: () -> Unit) {
    FirstButton(stringResource(R.string.dashboards_apply_range), onClick)
}

@Composable
internal fun RowScope.PanelBarActions(
    state: FullScreenPanelState.Content,
    onFilter: () -> Unit,
    onShare: (PanelShare) -> Unit,
    onAction: (FullScreenPanelAction) -> Unit,
) {
    val description = state.panel.description?.takeIf { it.isNotBlank() }
    val hasRefresh = !state.panel.isStatic
    val icons = listOf(description != null, state.queries.isNotEmpty(), hasRefresh).count { it }
    val isFilterInMenu = icons > MOST_ICONS - 1
    description?.let { DescriptionButton(it) }
    ConsoleButton(state, onOpen = { onAction(FullScreenPanelAction.OpenQuery(it)) })
    if (hasRefresh) RefreshButton(onRefresh = { onAction(FullScreenPanelAction.Refresh) })
    if (state.hasTable && !isFilterInMenu) FilterButton(onFilter)
    val filter = if (state.hasTable && isFilterInMenu) listOf(filterEntry(onFilter)) else emptyList()
    val entries = filter + logEntries(state, onAction) + shareEntries(state, onShare)
    if (entries.isNotEmpty()) OverflowMenu(Menu(entries))
}

private val FullScreenPanelState.Content.hasTable: Boolean
    get() = result.answer != null && (panel.content is PanelContent.Table || panel.content is LogsTableContent)

@Composable
private fun FilterButton(onFilter: () -> Unit) {
    IconButton(onClick = onFilter) {
        Icon(painterResource(Icons.drawable.ui_filter), stringResource(R.string.dashboards_filter_table))
    }
}

@Composable
@ReadOnlyComposable
private fun filterEntry(onFilter: () -> Unit) =
    Menu.Entry(stringResource(R.string.dashboards_filter_table), onFilter, icon = Icons.drawable.ui_filter)

@Composable
@ReadOnlyComposable
private fun logEntries(
    state: FullScreenPanelState.Content,
    onAction: (FullScreenPanelAction) -> Unit,
): List<Menu.Entry> =
    state.logs.map { logs ->
        val label = logs.label(state.logs.size)
        Menu.Entry(label, onClick = { onAction(ShowLogs(logs)) }, icon = Icons.drawable.ui_log)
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
