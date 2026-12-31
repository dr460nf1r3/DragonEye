package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import org.dr460nf1r3.dragoneye.core.ui.R
import org.dr460nf1r3.dragoneye.core.ui.button.BarTextButton
import org.dr460nf1r3.dragoneye.core.ui.theme.isFontLarge

/**
 * Replaces the [ScreenTopBar] while the user selects rows. [onSelectAll] is null if all rows are selected. With a large
 * font the title is only the number, so the button has enough space.
 */
@Composable
public fun SelectionTopBar(
    count: Int,
    onClose: () -> Unit,
    onSelectAll: (() -> Unit)?,
    modifier: Modifier = Modifier,
    scroll: BarScroll? = null,
) {
    val name = pluralStringResource(R.plurals.ui_selected, count, count)
    val title = if (isFontLarge) "$count" else name
    BarFrame(
        title = {
            BarTitle(
                title,
                Modifier.semantics {
                    contentDescription = name
                    liveRegion = LiveRegionMode.Polite
                },
            )
        },
        navigationIcon = {
            IconButton(onClose) { Icon(painterResource(R.drawable.ui_clear), stringResource(R.string.ui_close)) }
        },
        actions = {
            ActionPill(Modifier.leaving(smallestTitle(title) + titleMargins(hasBack = true))) {
                BarTextButton(
                    text = stringResource(R.string.ui_select_all),
                    onClick = { onSelectAll?.invoke() },
                    isEnabled = onSelectAll != null,
                )
            }
        },
        scroll = scroll,
        modifier = modifier,
    )
}
