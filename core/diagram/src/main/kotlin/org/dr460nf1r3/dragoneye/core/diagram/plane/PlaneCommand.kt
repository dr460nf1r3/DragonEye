package org.dr460nf1r3.dragoneye.core.diagram.plane

import androidx.annotation.StringRes
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.key
import org.dr460nf1r3.dragoneye.core.chart.panel.CommandKeys
import org.dr460nf1r3.dragoneye.core.chart.panel.isCommand
import org.dr460nf1r3.dragoneye.core.diagram.R

/** What a plane does without a gesture. A screen reader has each command as an action, a keyboard has its [keys]. */
internal enum class PlaneCommand(
    @param:StringRes val label: Int,
    val keys: List<Key>,
) {
    ZOOM_IN(R.string.diagram_zoom_in, CommandKeys.ZoomIn),
    ZOOM_OUT(R.string.diagram_zoom_out, CommandKeys.ZoomOut),
    LEFT(R.string.diagram_left, listOf(Key.DirectionLeft)),
    RIGHT(R.string.diagram_right, listOf(Key.DirectionRight)),
    UP(R.string.diagram_up, listOf(Key.DirectionUp)),
    DOWN(R.string.diagram_down, listOf(Key.DirectionDown)),
    SHOW_ALL(R.string.diagram_show_all, listOf(Key.Escape)),
}

internal fun KeyEvent.planeCommand(): PlaneCommand? =
    if (isCommand) PlaneCommand.entries.find { key in it.keys } else null
