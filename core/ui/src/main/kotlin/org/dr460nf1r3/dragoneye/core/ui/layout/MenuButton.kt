package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.ui.R
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark

private const val MAX_LINES = 3
private val MARK_SIZE = 20.dp

/** The last action of a top bar. It has the screens that the bar has no space for. */
@Composable
public fun OverflowMenu(
    menu: Menu,
    modifier: Modifier = Modifier,
) {
    MenuButton(
        icon = R.drawable.ui_more,
        description = stringResource(R.string.ui_more),
        menu = menu,
        modifier = modifier,
    )
}

@Composable
public fun MenuButton(
    @DrawableRes icon: Int,
    description: String,
    menu: Menu,
    modifier: Modifier = Modifier,
) {
    var isOpen by remember { mutableStateOf(false) }
    Box(modifier) {
        IconButton(onClick = { isOpen = true }) { Icon(painterResource(icon), description) }
        DropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            menu.entries.forEach { entry ->
                DropdownMenuItem(
                    text = { Text(entry.label, maxLines = MAX_LINES, overflow = TextOverflow.Ellipsis) },
                    trailingIcon = entry.mark?.let { { StatusMark(it.severity, it.description, size = MARK_SIZE) } },
                    onClick = {
                        isOpen = false
                        entry.onClick()
                    },
                )
            }
        }
    }
}
