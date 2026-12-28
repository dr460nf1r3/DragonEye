package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LoadingIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.withContext
import org.dr460nf1r3.dragoneye.core.chart.R

// The calculation for so few values fits between two pictures of an animation, also on a slow phone.
private const val QUICK_VALUES = 2_000

/**
 * The result of [calculate] for the [inputs]. With many [values] it comes from another thread. Until then the result is
 * the one for earlier inputs, or null at the start. A calculation always comes to its end, so a chart that moves faster
 * than its calculation still shows each result. The next calculation is the one for the newest inputs.
 */
@Composable
internal fun <T : Any> rememberCalculated(
    values: Int,
    vararg inputs: Any?,
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
    calculate: () -> T,
): T? {
    if (values <= QUICK_VALUES) return remember(*inputs) { calculate() }
    val newest by rememberUpdatedState(inputs.toList() to calculate)
    val result by produceState<T?>(null, dispatcher) {
        snapshotFlow { newest }
            .distinctUntilChangedBy { it.first }
            .collect { (_, calculation) -> value = withContext(dispatcher) { calculation() } }
    }
    return result
}

/** The place of a chart until its calculation has a result. */
@Composable
internal fun CalculatingChart(modifier: Modifier = Modifier) {
    val description = stringResource(R.string.chart_calculating)
    Box(contentAlignment = Alignment.Center, modifier = modifier.fillMaxSize()) {
        LoadingIndicator(Modifier.semantics { contentDescription = description })
    }
}
