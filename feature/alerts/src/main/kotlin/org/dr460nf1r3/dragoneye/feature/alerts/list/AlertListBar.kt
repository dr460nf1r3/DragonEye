package org.dr460nf1r3.dragoneye.feature.alerts.list

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.layout.BarMenu
import org.dr460nf1r3.dragoneye.core.ui.layout.BarScroll
import org.dr460nf1r3.dragoneye.core.ui.layout.Menu
import org.dr460nf1r3.dragoneye.core.ui.layout.OverflowMenu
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
    if (content != null && content.selection.isNotEmpty()) {
        val rows = content.rowKeys
        SelectionTopBar(
            count = content.selection.size,
            onClose = { actions.onSelect(emptySet()) },
            onSelectAll = { actions.onSelect(rows) }.takeIf { content.selection != rows },
            scroll = scroll,
        )
    } else {
        ScreenTopBar(
            title = stringResource(R.string.alerts_title),
            scroll = scroll,
            onBack = actions.onBack,
            subtitle = content?.takeIf { it.isTogether }?.run { profileCount(parts.size) },
            time = content?.takeUnless { it.isTogether }?.time,
            menu = menu,
        ) {
            if (content != null) FilterButton(content, actions.onChoose)
            LinkButtons(actions.links, areInMenu = menu != null)
        }
    }
}

@Composable
private fun FilterButton(
    state: AlertListState.Content,
    onChoose: (ListChoice) -> Unit,
) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    BarButton(icon = Icons.drawable.ui_filter, description = R.string.alerts_filter, onClick = { isOpen = true })
    if (isOpen) FilterSheet(state, onChoose, onDismiss = { isOpen = false })
}

// The button with the name of the profile needs the space of the icons.
@Composable
private fun RowScope.LinkButtons(
    links: AlertLinks,
    areInMenu: Boolean,
) {
    val silences = stringResource(R.string.alerts_silences)
    val history = stringResource(R.string.alerts_history)
    val onOpenHistory = { links.onOpenHistory(null) }
    val entries =
        listOf(
            Menu.Entry(silences, onClick = links.onOpenSilences, icon = R.drawable.alerts_silence),
            Menu.Entry(history, onClick = onOpenHistory, icon = Icons.drawable.ui_history),
        )
    if (!areInMenu) {
        BarButton(
            icon = R.drawable.alerts_silence,
            description = R.string.alerts_silences,
            onClick = links.onOpenSilences,
        )
        BarButton(icon = Icons.drawable.ui_history, description = R.string.alerts_history, onClick = onOpenHistory)
    }
    OverflowMenu(Menu(entries.takeIf { areInMenu }.orEmpty(), links.common.menuEntries()))
}

@Composable
@ReadOnlyComposable
private fun profileCount(count: Int): String = pluralStringResource(R.plurals.alerts_profiles, count, count)

@Composable
private fun BarButton(
    icon: Int,
    description: Int,
    onClick: () -> Unit,
) {
    IconButton(onClick) { Icon(painterResource(icon), stringResource(description)) }
}
