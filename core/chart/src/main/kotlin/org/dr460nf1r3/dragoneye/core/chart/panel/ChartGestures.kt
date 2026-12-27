package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import org.dr460nf1r3.dragoneye.core.chart.draw.PlotFrame

/**
 * [onTransform] gets the factor of the zoom, the place that it keeps from 0 to 1, and the part of the axis to move by.
 * [onCursor] gets the time under the finger. The last handler gets a touch first.
 */
@Composable
internal fun Modifier.chartGestures(
    frame: PlotFrame,
    onTransform: (factor: Double, focus: Double, fraction: Double) -> Unit,
    onCursor: (Long) -> Unit,
): Modifier {
    val currentFrame by rememberUpdatedState(frame)
    val currentTransform by rememberUpdatedState(onTransform)
    val currentCursor by rememberUpdatedState(onCursor)
    return pointerInput(Unit) {
        detectTransformGestures { centroid, pan, zoom, _ ->
            val area = currentFrame.area
            val focus = ((centroid.x - area.left) / area.width).coerceIn(minimumValue = 0f, maximumValue = 1f)
            currentTransform(zoom.toDouble(), focus.toDouble(), -pan.x.toDouble() / area.width)
        }
    }.pointerInput(Unit) {
        detectTapGestures { currentCursor(currentFrame.time(it.x)) }
    }.pointerInput(Unit) {
        detectDragGesturesAfterLongPress(
            onDragStart = { currentCursor(currentFrame.time(it.x)) },
            onDrag = { change, _ ->
                change.consume()
                currentCursor(currentFrame.time(change.position.x))
            },
        )
    }
}
