package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.roundToInt

/**
 * Where the last element of a top bar ends. A bar can be in a pane, so this is not always near the end of the window.
 */
internal class BarEnd {
    private var last: LayoutCoordinates? = null

    /** Marks the last element of the bar. */
    fun Modifier.asLast(): Modifier = onGloballyPositioned { last = it }

    /** The end in the window, or null if the element is not on the screen. */
    fun positionIn(direction: LayoutDirection): Int? =
        last?.takeIf { it.isAttached }?.let { element ->
            val start: Offset = element.positionInWindow()
            val end = if (direction == LayoutDirection.Ltr) start.x + element.size.width else start.x
            end.roundToInt()
        }
}
