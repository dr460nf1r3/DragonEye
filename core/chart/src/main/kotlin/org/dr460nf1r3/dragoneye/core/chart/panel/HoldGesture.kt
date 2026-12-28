package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerInputScope
import org.dr460nf1r3.dragoneye.core.chart.draw.PlotFrame

/**
 * A finger that stays before it moves takes the cursor with it and marks the time of its movement. A finger that lifts
 * at the same place adds an annotation, if the user can do this.
 */
internal suspend fun PointerInputScope.detectHold(
    frame: () -> PlotFrame,
    control: ChartControl,
) {
    var start = Offset.Zero
    var last = Offset.Zero
    var isMoving = false
    detectDragGesturesAfterLongPress(
        onDragStart = { place ->
            start = place
            last = place
            isMoving = !control.events.isAddingAllowed
            if (isMoving) control.cursor.touch(frame().time(place.x)) else control.cursor.hold(frame().time(place.x))
        },
        onDragEnd = {
            val from = frame().time(start.x)
            val until = frame().time(last.x)
            if (isMoving) {
                control.events.mark(minOf(a = from, b = until)..maxOf(a = from, b = until))
            } else {
                control.events.add(from..from)
            }
        },
        onDrag = { change, _ ->
            change.consume()
            last = change.position
            if ((last - start).getDistance() > viewConfiguration.touchSlop) isMoving = true
            if (isMoving) control.cursor.touch(frame().time(last.x))
        },
    )
}
