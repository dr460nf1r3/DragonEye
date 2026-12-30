package org.dr460nf1r3.dragoneye.core.ui.label

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.ui.R
import org.dr460nf1r3.dragoneye.core.ui.layout.Menu
import org.dr460nf1r3.dragoneye.core.ui.layout.MenuAnchor
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark

/**
 * A filter that is on or off, or one choice of a long list. A chosen chip has a check, which takes the place of the
 * [mark].
 */
@Composable
public fun ChoiceChip(
    text: String,
    isChosen: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    mark: Severity? = null,
) {
    FilterChip(
        selected = isChosen,
        onClick = onClick,
        label = { Text(text) },
        modifier = modifier,
        leadingIcon =
            when {
                isChosen -> {
                    { ChipIcon(R.drawable.ui_done) }
                }

                mark != null -> {
                    { StatusMark(mark, contentDescription = null, size = FilterChipDefaults.IconSize) }
                }

                else -> {
                    null
                }
            },
        shape = pillShape(),
    )
}

/** A filter whose choices are in a [menu]. The chip is chosen if one of the entries is. */
@Composable
public fun MenuChip(
    text: String,
    menu: Menu,
    modifier: Modifier = Modifier,
) {
    MenuAnchor(menu, modifier) { _, onOpenChange ->
        FilterChip(
            selected = menu.groups.any { entries -> entries.any { it.isChosen == true } },
            onClick = { onOpenChange(true) },
            label = { Text(text) },
            trailingIcon = { ChipIcon(R.drawable.ui_expand) },
            shape = pillShape(),
        )
    }
}

/** A chip that proposes a value or adds something. A value that is already there is a [Pill]. */
@Composable
public fun ActionChip(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
) {
    AssistChip(
        onClick = onClick,
        label = { Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        modifier = modifier,
        leadingIcon = icon?.let { { ChipIcon(it) } },
        shape = pillShape(),
    )
}

@Composable
private fun ChipIcon(
    @DrawableRes icon: Int,
) = Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize))
