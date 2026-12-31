package org.dr460nf1r3.dragoneye.feature.alerts.list

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.layout.BarAction
import org.dr460nf1r3.dragoneye.core.ui.layout.BarActions
import org.dr460nf1r3.dragoneye.core.ui.layout.BarMenu
import org.dr460nf1r3.dragoneye.core.ui.layout.BarScroll
import org.dr460nf1r3.dragoneye.core.ui.layout.ScreenTopBar
import org.dr460nf1r3.dragoneye.core.ui.layout.SelectionTopBar
import org.dr460nf1r3.dragoneye.core.ui.navigation.menuEntries
import org.dr460nf1r3.dragoneye.feature.alerts.R
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertLinks
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

/** The bar of the list, or the one of the selection as long as an alert is selected. */
@Composable
internal fun AlertListBar(
    content: AlertListState.Content?,
    actions: AlertListActions,
    scroll: BarScroll,
    menu: BarMenu?,
) {
    var isFilterOpen by rememberSaveable { mutableStateOf(false) }
    if (content != null && content.selection.isNotEmpty()) {
        val rows = content.rowKeys
        SelectionTopBar(
            count = content.selection.size,
            onClose = { actions.onSelect(emptySet()) },
            onSelectAll = { actions.onSelect(rows) }.takeIf { content.selection != rows },
            scroll = scroll,
        )
    } else {
        val filter = filterAction(onOpen = { isFilterOpen = true })
        ScreenTopBar(
            title = stringResource(R.string.alerts_title),
            scroll = scroll,
            onBack = actions.onBack,
            subtitle = content?.takeIf { it.isTogether }?.run { profileCount(parts.size) },
            time = content?.takeUnless { it.isTogether }?.time,
            menu = menu,
            actions =
                BarActions(
                    icons = listOf(filter.takeIf { content != null }) + links(actions.links),
                    common = actions.links.common.menuEntries(),
                ),
        )
        if (content != null && isFilterOpen) {
            FilterSheet(content, actions.onChoose, onDismiss = { isFilterOpen = false })
        }
    }
}

@Composable
@ReadOnlyComposable
private fun filterAction(onOpen: () -> Unit) =
    BarAction.Button(stringResource(R.string.alerts_filter), Icons.drawable.ui_filter, onOpen)

// The user needs the history least.
@Composable
@ReadOnlyComposable
private fun links(links: AlertLinks): List<BarAction> {
    val silences = stringResource(R.string.alerts_silences)
    val history = stringResource(R.string.alerts_history)
    return listOf(
        BarAction.Button(silences, R.drawable.alerts_silence, links.onOpenSilences),
        BarAction.Button(history, Icons.drawable.ui_history, onClick = { links.onOpenHistory(null) }),
    )
}

@Composable
@ReadOnlyComposable
private fun profileCount(count: Int): String = pluralStringResource(R.plurals.alerts_profiles, count, count)
