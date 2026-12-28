package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import org.dr460nf1r3.dragoneye.core.chart.data.CursorStops

/** The place of the cursor on the time axis, for a finger, a mouse and the keys. */
@Stable
internal class ChartCursor(
    private val stops: () -> CursorStops,
    private val haptics: HapticFeedback,
) {
    private var place by mutableStateOf<Long?>(null)

    /** Null without a cursor, and while its time is outside the visible one. */
    val time: Long? get() = place?.takeIf { it in stops().window }

    /** A finger feels each new value, because it covers the cursor. */
    fun touch(time: Long) {
        val before = this.time?.let(stops()::stopBefore)
        hover(time)
        val after = this.time?.let(stops()::stopBefore)
        if (after != null && after != before) {
            haptics.performHapticFeedback(
                if (stops().isSnapping) HapticFeedbackType.SegmentFrequentTick else HapticFeedbackType.SegmentTick,
            )
        }
    }

    /** A finger that waits for something else than a value feels a long press. */
    fun hold(time: Long) {
        hover(time)
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    fun hover(time: Long) {
        place = stops().placeFor(time)
    }

    fun step(isLater: Boolean) {
        place = stops().after(time, isLater)
    }

    fun hide() {
        place = null
    }
}
