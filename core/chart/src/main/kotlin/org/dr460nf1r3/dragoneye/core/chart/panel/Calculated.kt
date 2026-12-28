package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LoadingIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.dr460nf1r3.dragoneye.core.chart.R

// The calculation for so few values fits between two pictures of an animation.
private const val QUICK_VALUES = 20_000

/**
 * The result of [calculate] for the [inputs]. With many [values] it comes from another thread. Until then the result is
 * the one for the inputs before, or null at the start.
 */
@Composable
internal fun <T : Any> rememberCalculated(
    values: Int,
    vararg inputs: Any?,
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
    calculate: () -> T,
): T? {
    val currentCalculate by rememberUpdatedState(calculate)
    val isQuick = values <= QUICK_VALUES
    val quick = remember(isQuick, *inputs) { if (isQuick) calculate() else null }
    val slow by produceState<T?>(null, isQuick, *inputs) {
        if (!isQuick) value = withContext(dispatcher) { currentCalculate() }
    }
    return quick ?: slow
}

/** The place of a chart until its calculation has a result. */
@Composable
internal fun CalculatingChart(modifier: Modifier = Modifier) {
    val description = stringResource(R.string.chart_calculating)
    Box(contentAlignment = Alignment.Center, modifier = modifier.fillMaxSize()) {
        LoadingIndicator(Modifier.semantics { contentDescription = description })
    }
}
