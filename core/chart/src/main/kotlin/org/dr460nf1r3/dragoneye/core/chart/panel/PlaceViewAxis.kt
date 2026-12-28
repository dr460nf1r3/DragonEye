package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import org.dr460nf1r3.dragoneye.core.chart.math.ViewReach

private class PlaceViewAxis(
    private val shown: MutableState<LongRange>,
    override val reach: ViewReach,
    private val text: (Long) -> String,
) : ViewAxis {
    override val window: LongRange get() = shown.value
    override val isTime: Boolean get() = false

    override fun show(window: LongRange) {
        shown.value = window
    }

    override fun textOf(place: Long): String = text(place)
}

private val WINDOW_SAVER: Saver<MutableState<LongRange>, Any> =
    listSaver(
        save = { listOf(it.value.first, it.value.last) },
        restore = { (first, last) -> mutableStateOf(first..last) },
    )

/**
 * An axis of numbers or categories that starts with the [full] window. A zoom changes only the view, because the data
 * source has no question for a part of the numbers.
 */
@Composable
internal fun rememberViewAxis(
    full: LongRange,
    reach: ViewReach,
    text: (Long) -> String,
): ViewAxis {
    val shown = rememberSaveable(full, saver = WINDOW_SAVER) { mutableStateOf(full) }
    val currentText by rememberUpdatedState(text)
    return remember(shown, reach) { PlaceViewAxis(shown, reach) { currentText(it) } }
}
