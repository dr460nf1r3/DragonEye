package org.dr460nf1r3.dragoneye.core.ui.button

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.offset

/**
 * A text button at the start of a line. Its icon or its label starts where the text above it does, because the button
 * has no visible container. The touch target continues into the margin.
 */
@Composable
public fun EdgeTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
) {
    val padding = ButtonDefaults.TextButtonContentPadding
    LookButton(
        look = ButtonLook(ButtonDefaults.textButtonColors()),
        onClick = onClick,
        isEnabled = true,
        contentPadding = padding,
        modifier = modifier.startingBefore(padding.calculateStartPadding(LocalLayoutDirection.current)),
    ) { ButtonContent(text, iconMark(icon)) }
}

// The minimum width is then not zero, and Material thus does not centre a short label in a wider button.
private fun Modifier.startingBefore(overhang: Dp): Modifier =
    layout { measurable, constraints ->
        val space = overhang.roundToPx()
        val button = measurable.measure(constraints.offset(horizontal = space))
        layout(width = button.width - space, height = button.height) { button.placeRelative(x = -space, y = 0) }
    }
