package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * The windows that a chart showed and that did not come back from its caller. An answer to an older one of them says
 * nothing new. Each other window is a decision of the caller, for example a reset, and it counts more than all of them.
 */
@Stable
internal class UnansweredWindows {
    private var windows = emptyList<LongRange>()
    private var last by mutableStateOf<LongRange?>(null)

    /** The window to show while the caller has the [given] one. */
    fun newest(given: LongRange): LongRange = last?.takeIf { given in windows } ?: given

    /** The chart shows the [window] now, and the caller still has the [given] one. */
    fun add(
        given: LongRange,
        window: LongRange,
    ) {
        windows = (if (given in windows) windows else listOf(given)) + listOf(window)
        last = window
    }

    fun answer(given: LongRange) {
        windows = windows.dropWhile { it != given }
    }
}
