package org.dr460nf1r3.dragoneye.feature.query.console

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.CancellationException

/** Calls [onClose] at the end of the gesture for back. The value is the progress of the gesture from 0 to 1. */
@Composable
internal fun closeOnBack(
    isOpen: Boolean,
    onClose: () -> Unit,
): State<Float> {
    val progress = remember(isOpen) { mutableFloatStateOf(0f) }
    val currentOnClose by rememberUpdatedState(onClose)
    PredictiveBackHandler(enabled = isOpen) { events ->
        try {
            events.collect { progress.floatValue = it.progress }
            currentOnClose()
        } catch (cancelled: CancellationException) {
            progress.floatValue = 0f
            throw cancelled
        }
    }
    return progress
}
