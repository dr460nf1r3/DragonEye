package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputChange
import kotlin.math.abs

/** The fingers on the screen, the [center] of their places and their mean distance from it. */
internal class Touch(
    event: PointerEvent,
    placeOf: (PointerInputChange) -> Offset,
) {
    private val places = event.changes.filter { it.pressed }.associate { it.id to placeOf(it) }
    val fingers: Set<PointerId> get() = places.keys
    val center: Offset =
        places.values.fold(Offset.Zero) { sum, place -> sum + place } / places.size.coerceAtLeast(1).toFloat()
    val spread: Float =
        places.values.fold(0f) { sum, place -> sum + (place - center).getDistance() } /
            places.size.coerceAtLeast(1)

    fun isBeyond(
        slop: Float,
        start: Touch,
    ): Boolean = (center - start.center).getDistance() > slop || abs(spread - start.spread) > slop
}
