package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalInspectionMode
import org.dr460nf1r3.dragoneye.core.dashboard.CalculationThreads

internal val CALCULATION_THREADS = CalculationThreads()

/**
 * The result of [calculate] for the [inputs]. It never comes from the main thread, because a phone would miss frames
 * also for a small result. Until then the result is the one for the inputs before, or null at the start. Only one
 * calculation runs at a time, and the next one is for the newest inputs, so a zoom does not start one for each of its
 * steps. A preview has a single frame, so it does not wait.
 */
@Composable
internal fun <T : Any> rememberCalculated(
    vararg inputs: Any?,
    threads: CalculationThreads = CALCULATION_THREADS,
    calculate: () -> T,
): T? {
    val calculation = remember(*inputs) { calculate }
    if (LocalInspectionMode.current) return remember(calculation) { calculation() }
    val last = remember { mutableStateOf<T?>(null) }
    val newest = rememberUpdatedState(calculation)
    LaunchedEffect(threads) {
        snapshotFlow { newest.value }.collect { next -> last.value = threads.stoppable(next) }
    }
    return last.value
}
