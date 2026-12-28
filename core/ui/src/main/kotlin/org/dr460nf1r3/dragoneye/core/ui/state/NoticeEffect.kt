package org.dr460nf1r3.dragoneye.core.ui.state

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

/**
 * Shows the [text] of a [notice] in a snackbar until the user reads it, with a haptic for a success or a failure. The
 * [undo] is the label of the button that takes the action back, or null without one.
 */
@Composable
public fun NoticeEffect(
    notice: Any?,
    text: String?,
    isFailure: Boolean,
    host: SnackbarHostState,
    undo: String?,
    onUndo: () -> Unit,
    onConsume: () -> Unit,
) {
    val currentOnUndo by rememberUpdatedState(onUndo)
    val currentOnConsume by rememberUpdatedState(onConsume)
    val haptics = LocalHapticFeedback.current
    SideEffect(notice) {
        if (notice != null) {
            haptics.performHapticFeedback(if (isFailure) HapticFeedbackType.Reject else HapticFeedbackType.Confirm)
        }
    }
    LaunchedEffect(key1 = notice, key2 = host) {
        if (text != null) {
            val result = host.showSnackbar(text, actionLabel = undo, duration = SnackbarDuration.Long)
            if (result == SnackbarResult.ActionPerformed) currentOnUndo() else currentOnConsume()
        }
    }
}
