package org.dr460nf1r3.dragoneye.core.ui.button

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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
        modifier = modifier.intoMargin(start = padding.calculateStartPadding(LocalLayoutDirection.current)),
    ) { ButtonContent(text, iconMark(icon)) }
}

/**
 * Lets the button continue into the margin, so its label is at the edge. The minimum width is then not zero, and
 * Material thus does not centre a short label in a wider button.
 */
internal fun Modifier.intoMargin(
    start: Dp = 0.dp,
    end: Dp = 0.dp,
): Modifier =
    layout { measurable, constraints ->
        val space = (start + end).roundToPx()
        val button = measurable.measure(constraints.offset(horizontal = space))
        layout(width = button.width - space, height = button.height) {
            button.placeRelative(x = -start.roundToPx(), y = 0)
        }
    }
