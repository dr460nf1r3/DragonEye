package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.dp

private val ICON = 24.dp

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
