package org.dr460nf1r3.dragoneye.core.ui.button

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import org.dr460nf1r3.dragoneye.core.ui.layout.MenuAnchor

private const val MAX_LINES = 2

/** The text button on a floating toolbar or in the title of a sheet, which are its container. */
@Composable
public fun BarTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
    @DrawableRes icon: Int? = null,
) {
    LookButton(
        look = ButtonLook(ButtonDefaults.textButtonColors()),
        onClick = onClick,
        isEnabled = isEnabled,
        contentPadding = ButtonDefaults.TextButtonContentPadding,
        modifier = modifier,
    ) { ButtonContent(text, iconMark(icon), maxLines = MAX_LINES) }
}

/**
 * The main action of a floating toolbar, which is only an icon, and the menu that repeats it in an interval. The
 * layout of the two buttons sets the smallest target to zero for them, so they get their height here.
 */
@Composable
public fun BarSplitButton(
    @DrawableRes icon: Int,
    description: String,
    onClick: () -> Unit,
    choice: BarChoice,
    modifier: Modifier = Modifier,
) {
    val target = Modifier.heightIn(min = LocalMinimumInteractiveComponentSize.current)
    MenuAnchor(choice.menu, modifier) { isOpen, onOpenChange ->
        SplitButtonLayout(
            leadingButton = {
                SplitButtonDefaults.LeadingButton(onClick = onClick, modifier = target) {
                    ButtonIcon(icon, description)
                }
            },
            trailingButton = {
                SplitButtonDefaults.TrailingButton(
                    checked = isOpen,
                    onCheckedChange = onOpenChange,
                    enabled = choice.isEnabled,
                    modifier =
                        target.semantics {
                            contentDescription = choice.name
                            stateDescription = choice.state
                        },
                ) { ButtonContent(choice.value, hasMenu = true) }
            },
        )
    }
}
