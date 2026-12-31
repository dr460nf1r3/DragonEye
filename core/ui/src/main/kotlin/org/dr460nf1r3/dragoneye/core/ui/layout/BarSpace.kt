package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.times

/**
 * The only rule for the number of the icons of a bar with a large font. The icons do not get larger with the font, but
 * nothing of a usual title would be left next to them, so they move into the menu until the title is complete.
 *
 * The [width] is for the title and the icons together, and the [title] is the width of the whole title in its smallest
 * size.
 */
internal class BarSpace(
    private val width: Dp,
    private val title: Dp,
    private val icon: Dp,
) {
    /** At most [limit]. The [others] are the assistant and the menu, which are in the bar next to the given icons. */
    fun icons(
        limit: Int,
        others: (icons: Int) -> Int,
    ): Int {
        val rest = { icons: Int -> width - (icons + others(icons)) * icon }
        val choices = limit downTo 0
        return choices.firstOrNull { rest(it) >= title } ?: choices.maxBy(rest)
    }
}
