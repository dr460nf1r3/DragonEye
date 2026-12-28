package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.cancellation.CancellationException

/** Keeps the inputs of the panel whose calculation failed. */
@Stable
public class PanelFailure internal constructor(
    private val inputs: () -> Any = {},
    private val onFailure: (Throwable) -> Unit,
) {
    internal var failedInputs: Any? by mutableStateOf(null)
        private set

    /**
     * The [result], or the [last] one after a failure. Each error is caught here, but it counts for nothing if the
     * coroutine is cancelled or if the result [isNeeded] no more.
     */
    public suspend fun <T> guarded(
        last: T,
        isNeeded: () -> Boolean = { true },
        result: suspend () -> T,
    ): T =
        try {
            result()
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (expected: Throwable) {
            currentCoroutineContext().ensureActive()
            if (isNeeded()) {
                onFailure(expected)
                failedInputs = inputs()
            }
            last
        }
}
