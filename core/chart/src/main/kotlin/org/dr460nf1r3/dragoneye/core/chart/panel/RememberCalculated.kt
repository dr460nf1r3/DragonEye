package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Below this, the calculation is shorter than a frame, and another thread would only show the panel later.
private const val MAX_CELLS_IN_FRAME = 5_000

/**
 * The result of a [calculation] with this many [cells]. A long one is not on the main thread. It has null until its
 * first result, and then the previous result until the next one.
 */
@Composable
internal fun <T : Any> rememberCalculated(
    cells: Int,
    vararg keys: Any?,
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
    calculation: () -> T,
): T? {
    if (cells <= MAX_CELLS_IN_FRAME) return remember(*keys) { calculation() }
    val current by rememberUpdatedState(calculation)
    val result by produceState<T?>(initialValue = null, *keys) {
        value = withContext(dispatcher) { current() }
    }
    return result
}
