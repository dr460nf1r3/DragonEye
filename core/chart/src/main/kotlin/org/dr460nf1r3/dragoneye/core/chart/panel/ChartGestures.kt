package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import org.dr460nf1r3.dragoneye.core.chart.draw.PlotFrame

/**
 * Two fingers zoom the time axis, and one finger moves it. A tap, a finger that stays before it moves, and a mouse move
 * the cursor. The last handler gets a touch first.
 */
@Composable
internal fun Modifier.chartGestures(
    frame: PlotFrame,
    control: ChartControl,
): Modifier {
    val currentFrame by rememberUpdatedState(frame)
    return pointerInput(control) {
        detectTransformGestures { centroid, pan, zoom, _ ->
            val area = currentFrame.area
            val focus = ((centroid.x - area.left) / area.width).coerceIn(minimumValue = 0f, maximumValue = 1f)
            control.transform(
                factor = zoom.toDouble(),
                focus = focus.toDouble(),
                fraction = -pan.x.toDouble() / area.width,
            )
        }
    }.pointerInput(control) {
        detectTapGestures { control.cursor.touch(currentFrame.time(it.x)) }
    }.pointerInput(control) {
        detectDragGesturesAfterLongPress(
            onDragStart = { control.cursor.touch(currentFrame.time(it.x)) },
            onDrag = { change, _ ->
                change.consume()
                control.cursor.touch(currentFrame.time(change.position.x))
            },
        )
    }.pointerInput(control) {
        detectHover(
            onMove = { x -> control.cursor.hover(currentFrame.time(x)) },
            onExit = control.cursor::hide,
        )
    }
}

// With a button down the mouse moves the time axis, as a finger does.
private suspend fun PointerInputScope.detectHover(
    onMove: (x: Float) -> Unit,
    onExit: () -> Unit,
) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent()
            val pointer = event.changes.first()
            if (pointer.type == PointerType.Mouse && !pointer.pressed) {
                when (event.type) {
                    PointerEventType.Enter, PointerEventType.Move -> onMove(pointer.position.x)
                    PointerEventType.Exit -> onExit()
                }
            }
        }
    }
}
