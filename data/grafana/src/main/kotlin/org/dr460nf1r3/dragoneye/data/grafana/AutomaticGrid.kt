package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.GridPosition

private const val GRID_WIDTH = 24
private const val DEFAULT_COLUMNS = 3
private const val DEFAULT_HEIGHT = 320

// The height of a grid row and the gap below it, in the pixels of the web interface.
private const val ROW_PIXELS = 30
private const val GAP_PIXELS = 8

private val HEIGHTS = mapOf("short" to 168, "tall" to 512)

/** Gives each panel of an automatic grid a place in the fixed one, in lines from the left to the right. */
internal class AutomaticGrid(
    layout: JsonObject,
) {
    val columns: Int =
        (layout.whole("maxColumnCount") ?: DEFAULT_COLUMNS).coerceIn(minimumValue = 1, maximumValue = GRID_WIDTH)
    private val height = rowsFor(pixelsOf(layout))
    private var cell = 0

    /** The copies of a repeated panel need lines of their own, because their number is not known here. */
    fun next(isRepeated: Boolean): GridPosition {
        if (isRepeated) toNextLine()
        val width = GRID_WIDTH / columns
        val position =
            GridPosition(x = cell % columns * width, y = cell / columns * height, width = width, height = height)
        cell += 1
        if (isRepeated) toNextLine()
        return position
    }

    private fun toNextLine() {
        cell = (cell + columns - 1) / columns * columns
    }

    private fun pixelsOf(layout: JsonObject): Int {
        val mode = layout.text("rowHeightMode")
        val own = layout.whole("rowHeight").takeIf { mode == "custom" }
        return own ?: HEIGHTS[mode] ?: DEFAULT_HEIGHT
    }

    // A panel without a height is not visible.
    private fun rowsFor(pixels: Int): Int {
        val step = ROW_PIXELS + GAP_PIXELS
        return (pixels.coerceAtLeast(ROW_PIXELS) + GAP_PIXELS + step - 1) / step
    }
}
