package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerInputScope
import org.dr460nf1r3.dragoneye.core.chart.draw.PlotFrame

/**
 * A finger that stays before it moves takes the cursor with it and marks the time of its movement. A finger that lifts
 * at the same place adds an annotation, if the user can do this. A refresh can move the [frame] during the hold, so
 * each place becomes a time at once.
 */
internal suspend fun PointerInputScope.detectHold(
    frame: () -> PlotFrame,
    control: ChartControl,
) {
    var start = Offset.Zero
    var from = 0L
    var until = 0L
    var isMoving = false
    detectDragGesturesAfterLongPress(
        onDragStart = { place ->
            start = place
            from = frame().time(place.x)
            until = from
            isMoving = !control.events.isAddingAllowed
            if (isMoving) control.cursor.touch(from) else control.cursor.hold(from)
        },
        onDragEnd = {
            if (isMoving) {
                control.events.mark(minOf(a = from, b = until)..maxOf(a = from, b = until))
            } else {
                control.events.add(from..from)
            }
        },
        onDrag = { change, _ ->
            change.consume()
            until = frame().time(change.position.x)
            if ((change.position - start).getDistance() > viewConfiguration.touchSlop) isMoving = true
            if (isMoving) control.cursor.touch(until)
        },
    )
}
