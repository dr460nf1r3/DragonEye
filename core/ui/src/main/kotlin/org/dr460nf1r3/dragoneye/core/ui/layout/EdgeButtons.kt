package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset

private val ICON = 24.dp

/**
 * A text button at the start of a line. Its label starts where the text above it does, because the button has no
 * visible container. The touch target continues into the margin.
 */
@Composable
public fun EdgeTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val padding = ButtonDefaults.TextButtonContentPadding
    TextButton(
        onClick = onClick,
        modifier = modifier.startingBefore(padding.calculateStartPadding(LocalLayoutDirection.current)),
        contentPadding = padding,
        content = content,
    )
}

// The minimum width is then not zero, and Material thus does not centre a short label in a wider button.
private fun Modifier.startingBefore(overhang: Dp): Modifier =
    layout { measurable, constraints ->
        val space = overhang.roundToPx()
        val button = measurable.measure(constraints.offset(horizontal = space))
        layout(width = button.width - space, height = button.height) { button.placeRelative(x = -space, y = 0) }
    }

/**
 * For an icon button without a container at the end of a line. The icon ends where the content does, and the touch
 * target continues into the margin. With [isAtTop] the icon also starts at the top, for the corner of a card.
 */
public fun Modifier.iconAtEnd(isAtTop: Boolean = false): Modifier =
    layout { measurable, constraints ->
        val button = measurable.measure(constraints)
        val icon = ICON.roundToPx()
        val above = if (isAtTop) (button.height - icon) / 2 else 0
        layout(width = (button.width + icon) / 2, height = button.height - above) {
            button.placeRelative(x = 0, y = -above)
        }
    }
