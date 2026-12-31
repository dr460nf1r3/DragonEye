package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CheckableDropdownMenuItem
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.DropdownMenuPopupPositionProvider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorPosition
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.MenuItemShapes
import androidx.compose.material3.SelectableDropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import org.dr460nf1r3.dragoneye.core.ui.R
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

private const val MAX_LINES = 3

/**
 * The [menu] at the button that the [anchor] draws. All menus of the app are from this file.
 *
 * The groups stand out more than a card, because a menu can cover one. Their usual colour stands out less. The space
 * above and below them is for their shadow, because a content that scrolls cuts it off.
 */
@Composable
public fun MenuAnchor(
    menu: Menu,
    modifier: Modifier = Modifier,
    anchor: @Composable (isOpen: Boolean, onOpenChange: (Boolean) -> Unit) -> Unit,
) {
    PositionedMenu(menu = menu, position = belowAnchor(), modifier = modifier, anchor = anchor)
}

@Composable
internal fun belowAnchor(): DropdownMenuPopupPositionProvider =
    MenuDefaults.rememberDropdownMenuPopupPositionProvider(MenuAnchorPosition.Below)

/** A [MenuAnchor] whose menu is at the place that the [position] gives. */
@Composable
internal fun PositionedMenu(
    menu: Menu,
    position: DropdownMenuPopupPositionProvider,
    modifier: Modifier = Modifier,
    anchor: @Composable (isOpen: Boolean, onOpenChange: (Boolean) -> Unit) -> Unit,
) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    Box(modifier) {
        anchor(isOpen) { isOpen = it }
        DropdownMenuPopup(
            expanded = isOpen,
            onDismissRequest = { isOpen = false },
            popupPositionProvider = position,
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(vertical = MaterialTheme.spacing.lineGap),
        ) {
            menu.groups.forEachIndexed { index, entries ->
                if (index > 0) Spacer(Modifier.height(MenuDefaults.GroupSpacing))
                DropdownMenuGroup(
                    shapes = MenuDefaults.groupShape(index = index, count = menu.groups.size),
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = menuColor(),
                ) {
                    entries.forEachIndexed { place, entry ->
                        val onClick = entry.onClick
                        if (onClick == null) {
                            MenuFact(entry)
                        } else {
                            MenuItem(
                                entry = entry,
                                isMulti = menu.isMulti,
                                shapes = MenuDefaults.itemShape(index = place, count = entries.size),
                                onClick = {
                                    isOpen = menu.isMulti
                                    onClick()
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

// The check takes the place of the icon. An entry without an icon keeps this place free, so all texts are in one line.
@Composable
private fun MenuItem(
    entry: Menu.Entry,
    isMulti: Boolean,
    shapes: MenuItemShapes,
    onClick: () -> Unit,
) {
    val isChosen = entry.isChosen
    val text = @Composable { MenuText(entry.label) }
    val detail: (@Composable () -> Unit)? = entry.detail?.let { { MenuText(it, MaterialTheme.typography.bodySmall) } }
    val icon: (@Composable () -> Unit)? = entry.icon?.let { { MenuIcon(it) } }
    val check = @Composable { MenuIcon(R.drawable.ui_done) }
    val mark: (@Composable () -> Unit)? =
        entry.mark?.let { { StatusMark(it.severity, it.description, size = MenuDefaults.TrailingIconSize) } }
    val choiceColors = MenuDefaults.selectableItemColors(containerColor = menuColor())
    when {
        isChosen == null -> {
            DropdownMenuItem(
                onClick = onClick,
                text = text,
                shape = shapes.shape,
                leadingIcon = icon,
                trailingContent = mark,
                supportingText = detail,
                enabled = entry.isEnabled,
            )
        }

        isMulti -> {
            CheckableDropdownMenuItem(
                checked = isChosen,
                onCheckedChange = { onClick() },
                text = text,
                shapes = shapes,
                leadingIcon = icon ?: {},
                checkedLeadingIcon = check,
                trailingContent = mark,
                supportingText = detail,
                enabled = entry.isEnabled,
                colors = choiceColors,
            )
        }

        else -> {
            SelectableDropdownMenuItem(
                selected = isChosen,
                onClick = onClick,
                text = text,
                shapes = shapes,
                leadingIcon = icon ?: {},
                selectedLeadingIcon = check,
                trailingContent = mark,
                supportingText = detail,
                enabled = entry.isEnabled,
                colors = choiceColors,
            )
        }
    }
}

// Its place and its fonts are the ones of the entries around it.
@Composable
private fun MenuFact(entry: Menu.Entry) {
    Column(
        modifier = Modifier.padding(MaterialTheme.spacing.cardPadding).semantics(mergeDescendants = true) {},
    ) {
        MenuText(entry.label, MaterialTheme.typography.labelLarge)
        entry.detail?.let { MenuText(it, MaterialTheme.typography.bodySmall) }
    }
}

@Composable
private fun MenuText(
    text: String,
    style: TextStyle = LocalTextStyle.current,
) {
    Text(text = text, style = style, maxLines = MAX_LINES, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun MenuIcon(icon: Int) {
    Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(MenuDefaults.LeadingIconSize))
}

@Composable
@ReadOnlyComposable
private fun menuColor() = MaterialTheme.colorScheme.surfaceContainerHigh
