package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.annotation.StringRes
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import org.dr460nf1r3.dragoneye.core.chart.R

/**
 * What a chart does without a gesture. A screen reader has each command as an action, and a keyboard has it on the
 * [keys], of which the first one is in the list of the shortcuts. Null for [hasShift] permits both.
 */
internal enum class ChartCommand(
    @param:StringRes val label: Int,
    val keys: List<Key>,
    val hasShift: Boolean? = null,
) {
    PREVIOUS_VALUE(R.string.chart_previous_value, listOf(Key.DirectionLeft), hasShift = false),
    NEXT_VALUE(R.string.chart_next_value, listOf(Key.DirectionRight), hasShift = false),
    EARLIER(R.string.chart_earlier, listOf(Key.DirectionLeft), hasShift = true),
    LATER(R.string.chart_later, listOf(Key.DirectionRight), hasShift = true),

    ZOOM_IN(R.string.chart_zoom_in, CommandKeys.ZoomIn),
    ZOOM_OUT(R.string.chart_zoom_out, CommandKeys.ZoomOut),
    HIDE_CURSOR(R.string.chart_hide_cursor, listOf(Key.Escape)),
    SHOW_EVENTS(R.string.chart_show_events, listOf(Key.E)),
    ADD_ANNOTATION(R.string.chart_add_annotation, listOf(Key.A)),
}

internal fun KeyEvent.chartCommand(): ChartCommand? =
    ChartCommand.entries
        .find { key in it.keys && (it.hasShift == null || it.hasShift == isShiftPressed) }
        ?.takeIf { isCommand }

/** The text of the command on an axis of time, or on one of numbers or categories. */
@StringRes
internal fun ChartCommand.labelOn(axis: ViewAxis): Int =
    when {
        axis.isTime -> label
        this == ChartCommand.EARLIER -> R.string.chart_move_left
        this == ChartCommand.LATER -> R.string.chart_move_right
        else -> label
    }
