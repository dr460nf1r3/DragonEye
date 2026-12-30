package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.material3.DropdownMenuPopupPositionProvider
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection

/**
 * The place of a menu that ends where the [bar] does. For [below], the anchor is as wide as the menu, so Material still
 * keeps the menu in the window.
 */
internal class BelowBarEnd(
    private val below: DropdownMenuPopupPositionProvider,
    private val bar: BarEnd,
) : DropdownMenuPopupPositionProvider by below {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val end = bar.positionIn(layoutDirection)
        val left = if (layoutDirection == LayoutDirection.Ltr) end?.minus(popupContentSize.width) else end
        val anchor =
            if (left == null) anchorBounds else anchorBounds.copy(left = left, right = left + popupContentSize.width)
        return below.calculatePosition(
            anchorBounds = anchor,
            windowSize = windowSize,
            layoutDirection = layoutDirection,
            popupContentSize = popupContentSize,
        )
    }
}
