package org.dr460nf1r3.dragoneye.core.ui.button

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import org.dr460nf1r3.dragoneye.core.ui.R
import org.dr460nf1r3.dragoneye.core.ui.layout.Menu
import org.dr460nf1r3.dragoneye.core.ui.layout.MenuAnchor

/**
 * An action with a [menu] of its variants, in the look of a [SecondButton]. On an area in the colour of a severity
 * ([isOnSeverity]) it looks like a [NoticeButton]. TalkBack reads the [menuDescription] for the arrow.
 */
@Composable
public fun SplitButton(
    text: String,
    onClick: () -> Unit,
    menu: Menu,
    menuDescription: String,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
    isOnSeverity: Boolean = false,
) {
    val look = if (isOnSeverity) noticeLook(isEnabled) else ButtonLook(ButtonDefaults.filledTonalButtonColors())
    MenuAnchor(menu, modifier) { isOpen, onOpenChange ->
        SplitButtonLayout(
            leadingButton = {
                SplitButtonDefaults.LeadingButton(
                    onClick = onClick,
                    enabled = isEnabled,
                    colors = look.colors,
                    elevation = null,
                    border = look.border,
                    contentPadding = leadingPadding(),
                ) { ButtonContent(text) }
            },
            trailingButton = {
                SplitButtonDefaults.TrailingButton(
                    checked = isOpen,
                    onCheckedChange = onOpenChange,
                    enabled = isEnabled,
                    colors = look.colors,
                    elevation = null,
                    border = look.border,
                ) { ButtonIcon(R.drawable.ui_expand, menuDescription) }
            },
        )
    }
}

// Material has no space above the text, so with a large font the button would be lower than the ones next to it.
@Composable
@ReadOnlyComposable
private fun leadingPadding(): PaddingValues {
    val sides = SplitButtonDefaults.SmallLeadingButtonContentPadding
    val direction = LocalLayoutDirection.current
    return PaddingValues(
        start = sides.calculateStartPadding(direction),
        top = ButtonDefaults.ContentPadding.calculateTopPadding(),
        end = sides.calculateEndPadding(direction),
        bottom = ButtonDefaults.ContentPadding.calculateBottomPadding(),
    )
}
