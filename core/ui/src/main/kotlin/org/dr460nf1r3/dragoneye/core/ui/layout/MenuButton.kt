package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.annotation.DrawableRes
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.R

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
        modifier = modifier.asOverflowMenu(),
    )
}

@Composable
public fun MenuButton(
    @DrawableRes icon: Int,
    description: String,
    menu: Menu,
    modifier: Modifier = Modifier,
) {
    MenuAnchor(menu, modifier) { _, onOpenChange ->
        IconButton(onClick = { onOpenChange(true) }) { Icon(painterResource(icon), description) }
    }
}
