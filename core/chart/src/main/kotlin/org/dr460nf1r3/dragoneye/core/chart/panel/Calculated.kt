package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The result of the [calculation] for the [key]. A large one leaves the main thread, and until it is ready there is the
 * result before it, or null.
 */
@Composable
internal fun <K, T : Any> rememberCalculated(
    key: K,
    isLarge: Boolean,
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
    calculation: (K) -> T,
): T? {
    val now = remember(key, isLarge) { if (isLarge) null else calculation(key) }
    var later by remember { mutableStateOf<T?>(null) }
    val latest by rememberUpdatedState(calculation)
    LaunchedEffect(key, isLarge) {
        later = if (isLarge) withContext(dispatcher) { latest(key) } else null
    }
    return now ?: later
}
