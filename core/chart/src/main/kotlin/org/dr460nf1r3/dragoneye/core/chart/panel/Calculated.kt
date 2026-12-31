package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LoadingIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.referentialEqualityPolicy
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.delay
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.dashboard.CalculationThreads
import org.dr460nf1r3.dragoneye.core.ui.share.PictureAwaits
import kotlin.time.Duration.Companion.milliseconds

// A calculation is mostly faster than this, and an indicator for a single frame would only flash.
private val INDICATOR_DELAY = 200.milliseconds

internal val CALCULATION_THREADS = CalculationThreads()

/**
 * The result of [calculate] for the [inputs]. It never comes from the main thread, because a phone would miss frames
 * also for a small result. Until then the result is the one for the inputs before, or null at the start. Only one
 * calculation runs at a time, and the next one is for the newest inputs, so a zoom does not start one for each of its
 * steps. A preview has a single frame, so it does not wait. After an error, the [PanelBoundary] has a message. A result
 * is never compared with the last one, because that would read all of their values on the main thread.
 */
@Composable
internal fun <T : Any> rememberCalculated(
    vararg inputs: Any?,
    threads: CalculationThreads = CALCULATION_THREADS,
    calculate: () -> T,
): T? {
    val calculation = remember(*inputs) { calculate }
    if (LocalInspectionMode.current) return remember(calculation) { calculation() }
    val last = remember { mutableStateOf<T?>(null, referentialEqualityPolicy()) }
    var done by remember { mutableStateOf<(() -> T)?>(null) }
    val newest = rememberUpdatedState(calculation)
    val failure = LocalPanelFailure.current
    LaunchedEffect(threads, failure) {
        snapshotFlow { newest.value }.collect { next ->
            last.value = failure.guarded(last.value, isNeeded = { newest.value === next }) { threads.stoppable(next) }
            done = next
        }
    }
    PictureAwaits(isRunning = done !== calculation)
    return last.value
}

/** The [chart] of the result of [rememberCalculated]. It fills the place of the panel. */
@Composable
internal fun <T : Any> Calculated(
    vararg inputs: Any?,
    calculate: () -> T,
    modifier: Modifier = Modifier,
    chart: @Composable (T) -> Unit,
) {
    val result = rememberCalculated(*inputs, calculate = calculate)
    Box(modifier, propagateMinConstraints = true) { if (result == null) CalculatingPanel() else chart(result) }
}

/** The place of a chart or a diagram until its calculation has a result. */
@Composable
public fun CalculatingPanel(modifier: Modifier = Modifier) {
    val description = stringResource(R.string.chart_calculating)
    val isSlow by produceState(initialValue = false) {
        delay(INDICATOR_DELAY)
        value = true
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.fillMaxSize().semantics { contentDescription = description },
    ) {
        if (isSlow) LoadingIndicator()
    }
}

/** An input that is only equal to itself, because a comparison of two results would read all of their values. */
internal data class SameObject(
    private val value: Any,
) {
    override fun equals(other: Any?): Boolean = other is SameObject && other.value === value

    override fun hashCode(): Int = System.identityHashCode(value)
}
