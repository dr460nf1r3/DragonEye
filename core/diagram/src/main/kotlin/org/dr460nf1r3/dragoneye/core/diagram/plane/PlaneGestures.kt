package org.dr460nf1r3.dragoneye.core.diagram.plane

import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import kotlin.math.abs

/** Two fingers zoom the plane, one finger moves it, and a tap selects. The last handler gets a touch first. */
@Composable
internal fun Modifier.planeGestures(
    control: PlaneControl,
    onTap: (Offset) -> Unit,
): Modifier {
    val currentOnTap by rememberUpdatedState(onTap)
    return pointerInput(control) { detectMovement(control) }
        .pointerInput(control) {
            detectTapGestures(onDoubleTap = control::zoomIn, onTap = { currentOnTap(it) })
        }
}

/** The gestures need two fingers or a drag, so a screen reader, a switch and a keyboard have the same as commands. */
@Composable
internal fun Modifier.planeCommands(
    control: PlaneControl,
    description: String,
): Modifier {
    val labels = PlaneCommand.entries.associateWith { stringResource(it.label) }
    return semantics {
        contentDescription = description
        customActions =
            labels.map { (command, label) ->
                CustomAccessibilityAction(label) {
                    control.perform(command)
                    true
                }
            }
    }.onKeyEvent { event -> event.planeCommand()?.also(control::perform) != null }
        .focusable()
}

private suspend fun PointerInputScope.detectMovement(control: PlaneControl) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        control.stop()
        val movement = Movement(viewConfiguration.touchSlop)
        var isOwn: Boolean
        do {
            val event = awaitPointerEvent()
            isOwn = event.changes.none(PointerInputChange::isConsumed)
            if (isOwn && movement.follows(event)) {
                control.transform(
                    focus = event.calculateCentroid(useCurrent = false),
                    distance = event.calculatePan(),
                    zoom = event.calculateZoom(),
                )
                event.changes.filter(PointerInputChange::positionChanged).forEach(PointerInputChange::consume)
            }
        } while (isOwn && event.changes.any(PointerInputChange::pressed))
        if (isOwn && movement.hasStarted) control.fling(movement.velocity())
    }
}

/** A gesture from the first touch to the last one. It starts after a way of [slop] pixels, so a tap is none. */
private class Movement(
    private val slop: Float,
) {
    private val tracker = VelocityTracker()
    private var fingers = 1
    private var distance = Offset.Zero
    private var zoom = 1f
    var hasStarted = false
        private set

    fun velocity() = tracker.calculateVelocity()

    /** False for an event that does not move the plane. */
    fun follows(event: PointerEvent): Boolean {
        track(event.changes)
        if (!hasStarted) {
            zoom *= event.calculateZoom()
            distance += event.calculatePan()
            val spread = abs(1 - zoom) * event.calculateCentroidSize(useCurrent = false)
            hasStarted = spread > slop || distance.getDistance() > slop
        }
        return hasStarted && event.changes.any(PointerInputChange::pressed)
    }

    // The speed of two fingers says nothing about the plane, and a lifted finger moves the point between them.
    private fun track(changes: List<PointerInputChange>) {
        val pressed = changes.count(PointerInputChange::pressed)
        if (pressed > 0 && pressed != fingers) {
            tracker.resetTracking()
            fingers = pressed
        }
        changes.singleOrNull()?.let(tracker::addPointerInputChange)
    }
}
