package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LoadingIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalWithComputedDefaultOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.chart.data.PanelField
import org.dr460nf1r3.dragoneye.core.dashboard.CalculationThreads

// The calculation for so few values fits between two pictures of an animation.
private const val QUICK_VALUES = 20_000

private val THREADS = CalculationThreads()

/** The threads of all charts. A test provides its own ones, because it must know when a calculation ends. */
internal val LocalCalculationThreads: ProvidableCompositionLocal<CalculationThreads> =
    compositionLocalWithComputedDefaultOf { THREADS }

/**
 * The result of [calculate] for the [inputs]. With many [values] it comes from another thread. Until then the result is
 * the one for the inputs before, or null at the start. Only one calculation runs at a time, and the next one is for the
 * newest inputs, so a zoom does not start one for each of its steps.
 */
@Composable
internal fun <T : Any> rememberCalculated(
    values: Int,
    vararg inputs: Any?,
    calculate: () -> T,
): T? {
    val isQuick = values <= QUICK_VALUES
    val calculation = remember(isQuick, *inputs) { calculate }
    val quick = remember(calculation) { if (isQuick) calculation() else null }
    val last = remember { mutableStateOf<T?>(null) }
    if (isQuick) {
        SideEffect { last.value = quick }
    } else {
        val threads = LocalCalculationThreads.current
        val newest = rememberUpdatedState(calculation)
        LaunchedEffect(threads) {
            snapshotFlow { newest.value }.collect { next -> last.value = threads.calculate { next() } }
        }
    }
    return quick ?: last.value
}

/** The [chart] of the result that [rememberCalculated] gives for the same arguments. It fills its place. */
@Composable
internal fun <T : Any> Calculated(
    values: Int,
    vararg inputs: Any?,
    calculate: () -> T,
    modifier: Modifier = Modifier,
    chart: @Composable (T) -> Unit,
) {
    val result = rememberCalculated(values, *inputs, calculate = calculate)
    Box(modifier, propagateMinConstraints = true) { if (result == null) CalculatingChart() else chart(result) }
}

/** The place of a chart until its calculation has a result. */
@Composable
internal fun CalculatingChart(modifier: Modifier = Modifier) {
    val description = stringResource(R.string.chart_calculating)
    Box(contentAlignment = Alignment.Center, modifier = modifier.fillMaxSize()) {
        LoadingIndicator(Modifier.semantics { contentDescription = description })
    }
}

/** The number of values of all fields, which says how long a calculation takes. */
internal val List<PanelField>.values: Int get() = sumOf { it.field.column.size }
