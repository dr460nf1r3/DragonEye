package org.dr460nf1r3.dragoneye.feature.dashboards.panel

import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.dashboard.model.LogsTableContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelExpression
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelLogs
import org.dr460nf1r3.dragoneye.core.ui.button.FirstButton
import org.dr460nf1r3.dragoneye.core.ui.button.SecondButton
import org.dr460nf1r3.dragoneye.core.ui.layout.BarAction
import org.dr460nf1r3.dragoneye.core.ui.layout.BarActions
import org.dr460nf1r3.dragoneye.core.ui.layout.Menu
import org.dr460nf1r3.dragoneye.feature.dashboards.R
import org.dr460nf1r3.dragoneye.feature.dashboards.component.isStatic
import org.dr460nf1r3.dragoneye.feature.dashboards.panel.FullScreenPanelAction.ShowLogs
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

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

/** The filter always leaves space for the assistant, so the user finds it in the same place with and without one. */
@Composable
@ReadOnlyComposable
internal fun panelActions(
    state: FullScreenPanelState.Content,
    onFilter: () -> Unit,
    onShare: (PanelShare) -> Unit,
    onAction: (FullScreenPanelAction) -> Unit,
): BarActions =
    BarActions(
        icons =
            listOfNotNull(
                state.panel.description
                    ?.takeIf { it.isNotBlank() }
                    ?.let { explanation(it) },
                consoleAction(state, onOpen = { onAction(FullScreenPanelAction.OpenQuery(it)) }),
                refreshAction { onAction(FullScreenPanelAction.Refresh) }.takeUnless { state.panel.isStatic },
                filterAction(onFilter).takeIf { state.hasTable },
            ),
        entries = logEntries(state, onAction) + shareEntries(state, onShare),
    )

private val FullScreenPanelState.Content.hasTable: Boolean
    get() = result.answer != null && (panel.content is PanelContent.Table || panel.content is LogsTableContent)

@Composable
@ReadOnlyComposable
private fun explanation(text: String) =
    BarAction.Explanation(stringResource(R.string.dashboards_description), R.drawable.dashboards_info, text)

@Composable
@ReadOnlyComposable
private fun consoleAction(
    state: FullScreenPanelState.Content,
    onOpen: (PanelExpression) -> Unit,
): BarAction? {
    val label = stringResource(R.string.dashboards_console)
    val icon = Icons.drawable.ui_query
    val queries = state.queries
    return when (queries.size) {
        0 -> {
            null
        }

        1 -> {
            BarAction.Button(label, icon, onClick = { onOpen(queries.single()) })
        }

        else -> {
            val entries =
                queries.map { query ->
                    val name = stringResource(Icons.string.ui_name_and_value, query.refId, query.expression)
                    Menu.Entry(name, onClick = { onOpen(query) })
                }
            BarAction.Choice(label, icon, entries)
        }
    }
}

@Composable
@ReadOnlyComposable
private fun refreshAction(onRefresh: () -> Unit): BarAction {
    val haptics = LocalHapticFeedback.current
    val refresh = {
        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        onRefresh()
    }
    return BarAction.Button(stringResource(R.string.dashboards_refresh), R.drawable.dashboards_refresh, refresh)
}

@Composable
@ReadOnlyComposable
private fun filterAction(onFilter: () -> Unit) =
    BarAction.Button(
        label = stringResource(R.string.dashboards_filter_table),
        icon = Icons.drawable.ui_filter,
        onClick = onFilter,
        isLeavingSpace = true,
    )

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
