package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.painterResource
import org.dr460nf1r3.dragoneye.core.ui.button.ToggleIconButton
import org.dr460nf1r3.dragoneye.core.ui.button.toggling

/** The first icons of the [actions], as many as are [shown], then the assistant and the menu with the other ones. */
@Composable
internal fun BarIcons(
    actions: BarActions,
    shown: Int,
    onOpenAssistant: (() -> Unit)?,
) {
    var explanation by remember { mutableStateOf("") }
    actions.icons.take(shown).forEach { action -> action?.let { BarIcon(it) } }
    onOpenAssistant?.let { AssistantButton(it) }
    if (actions.hasMenu(shown)) {
        Explained(explanation, isOnTouch = false) { show ->
            val moved =
                actions.movedEntries(shown) { text ->
                    explanation = text
                    show()
                }
            OverflowMenu(Menu(moved + actions.entries, actions.common))
        }
    }
}

@Composable
private fun BarIcon(action: BarAction) {
    when (action) {
        is BarAction.Button -> {
            IconButton(onClick = action.onClick, enabled = action.isEnabled) { BarIconImage(action) }
        }

        is BarAction.Choice -> {
            MenuButton(icon = action.icon, description = action.label, menu = Menu(action.entries))
        }

        is BarAction.Explanation -> {
            Explained(action.text) { show -> IconButton(onClick = show) { BarIconImage(action) } }
        }

        is BarAction.Toggle -> {
            ToggleIconButton(
                icon = action.icon,
                description = action.label,
                isOn = action.isOn,
                onChange = action.onChange,
            )
        }
    }
}

@Composable
private fun BarIconImage(action: BarAction) {
    Icon(painterResource(action.icon), contentDescription = action.label)
}

@Composable
private fun BarActions.movedEntries(
    shown: Int,
    onExplain: (text: String) -> Unit,
): List<Menu.Entry> {
    val moved = icons.subList(fromIndex = shown, toIndex = icons.size)
    return moved.flatMap { it?.menuEntries(onExplain).orEmpty() }
}

@Composable
private fun BarAction.menuEntries(onExplain: (text: String) -> Unit): List<Menu.Entry> =
    when (this) {
        is BarAction.Button -> {
            listOf(Menu.Entry(label = label, onClick = onClick, icon = icon, isEnabled = isEnabled))
        }

        is BarAction.Choice -> {
            entries.map { it.copy(label = label, icon = icon, detail = it.label) }
        }

        is BarAction.Explanation -> {
            listOf(Menu.Entry(label, onClick = { onExplain(text) }, icon = icon))
        }

        is BarAction.Toggle -> {
            val change = toggling(onChange)
            listOf(Menu.Entry(label = label, onClick = { change(!isOn) }, icon = icon, isChosen = isOn))
        }
    }
