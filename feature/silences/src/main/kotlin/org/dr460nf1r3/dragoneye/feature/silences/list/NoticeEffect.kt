package org.dr460nf1r3.dragoneye.feature.silences.list

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.state.message
import org.dr460nf1r3.dragoneye.core.ui.time.timeText
import org.dr460nf1r3.dragoneye.feature.silences.R
import java.time.ZoneId

/** Shows the [notice] in a snackbar until the user reads or undoes it. */
@Composable
internal fun NoticeEffect(
    notice: SilenceNotice?,
    zone: ZoneId,
    host: SnackbarHostState,
    onUndo: () -> Unit,
    onConsume: () -> Unit,
) {
    val text = notice?.text(zone)
    val undo = stringResource(R.string.silences_undo).takeIf { notice?.change != null }
    val currentOnUndo by rememberUpdatedState(onUndo)
    val currentOnConsume by rememberUpdatedState(onConsume)
    val haptics = LocalHapticFeedback.current
    SideEffect(notice) {
        if (notice != null) {
            val isFailure = notice is SilenceNotice.Failed
            haptics.performHapticFeedback(if (isFailure) HapticFeedbackType.Reject else HapticFeedbackType.Confirm)
        }
    }
    LaunchedEffect(notice, host) {
        if (text != null) {
            val result = host.showSnackbar(text, actionLabel = undo, duration = SnackbarDuration.Long)
            if (result == SnackbarResult.ActionPerformed) currentOnUndo() else currentOnConsume()
        }
    }
}

@Composable
@ReadOnlyComposable
private fun SilenceNotice.text(zone: ZoneId): String =
    when (this) {
        is SilenceNotice.Extended -> {
            stringResource(R.string.silences_extended, timeText(zone).moment(end))
        }

        is SilenceNotice.Ended -> {
            stringResource(R.string.silences_was_ended)
        }

        is SilenceNotice.Failed -> {
            val message = error.message()
            stringResource(R.string.silences_failed, message.title, message.explanation)
        }
    }
