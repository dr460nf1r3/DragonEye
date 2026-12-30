package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.util.fastAny
import org.dr460nf1r3.dragoneye.core.chart.draw.PlotFrame

/**
 * Two fingers zoom the axis, and one finger moves it. The place below the fingers stays there from the first touch on,
 * so the chart also makes up for the slop that tells a movement from a tap. `detectTransformGestures` of Compose only
 * gives the steps between two events, whose sum misses the slop and all that a limit cut off.
 */
internal suspend fun PointerInputScope.detectMovement(
    frame: () -> PlotFrame,
    control: ChartControl,
) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        val movement = Movement(start = Touch(currentEvent) { it.position }, frame = frame, control = control)
        do {
            val event = awaitPointerEvent()
            val isGoingOn = event.changes.fastAny { it.pressed } && event.changes.none { it.isConsumed }
            if (isGoingOn && movement.follow(event, viewConfiguration.touchSlop)) event.changes.forEach { it.consume() }
        } while (isGoingOn)
    }
}

/** One movement, from the first finger on the screen to the last one. */
private class Movement(
    start: Touch,
    private val frame: () -> PlotFrame,
    private val control: ChartControl,
) {
    private var held = start
    private var grip = gripOf(start)
    private var isMoving = false

    /** False until the fingers moved more than the [slop], because the event can be a part of a tap. */
    fun follow(
        event: PointerEvent,
        slop: Float,
    ): Boolean {
        val touch = Touch(event) { it.position }
        if (touch.fingers != held.fingers) {
            held = Touch(event) { if (it.previousPressed) it.previousPosition else it.position }
            grip = gripOf(held)
        }
        isMoving = isMoving || touch.isBeyond(slop, held)
        if (isMoving) control.follow(grip, focus = frame().focusOf(touch), spread = touch.spread)
        return isMoving
    }

    private fun gripOf(touch: Touch): ChartGrip =
        frame().let { ChartGrip(it, focus = it.focusOf(touch), spread = touch.spread) }

    // The fingers can be on the labels beside the plot.
    private fun PlotFrame.focusOf(touch: Touch): Double = (touch.center.x - area.left).toDouble() / area.width
}
