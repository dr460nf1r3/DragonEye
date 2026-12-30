package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.dr460nf1r3.dragoneye.core.ui.theme.isFontLarge
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/**
 * Separate buttons of which several can be on, for a few values. One value of a few is a [ConnectedChoice].
 *
 * With [isFilled] they share the line, and a pressed button grows while the ones next to it shrink. A group with this
 * motion cannot wrap, so with a large font the buttons have their own width. The [description] is for TalkBack, if the
 * label is an abbreviation.
 */
@Composable
public fun <T> MultiChoice(
    options: Iterable<T>,
    isChosen: (T) -> Boolean,
    onToggle: (T) -> Unit,
    modifier: Modifier = Modifier,
    isFilled: Boolean = false,
    description: ((T) -> String)? = null,
    label: @Composable (T) -> String,
) {
    val button: @Composable (T, Modifier, MutableInteractionSource?) -> Unit = { option, inGroup, interactions ->
        val name = description?.invoke(option)
        ToggleButton(
            checked = isChosen(option),
            onCheckedChange = { onToggle(option) },
            modifier = if (name == null) inGroup else inGroup.semantics { contentDescription = name },
            colors = choiceColors(),
            interactionSource = interactions,
        ) { Text(label(option)) }
    }
    if (!isFilled || isFontLarge) {
        ChipRow(modifier) { options.forEach { button(it, Modifier, null) } }
        return
    }
    VisibleSizes {
        ButtonGroup(
            overflowIndicator = { menu -> ButtonGroupDefaults.OverflowIndicator(menu) },
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.chipGap),
        ) {
            options.forEach { option ->
                customItem(
                    buttonGroupContent = {
                        val interactions = remember { MutableInteractionSource() }
                        button(option, Modifier.weight(1f).animateWidth(interactions), interactions)
                    },
                    menuContent = {
                        DropdownMenuItem(onClick = { onToggle(option) }, text = { Text(label(option)) })
                    },
                )
            }
        }
    }
}
