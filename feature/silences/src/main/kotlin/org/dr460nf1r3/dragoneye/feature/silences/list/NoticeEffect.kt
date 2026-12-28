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
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.state.isWriteRepeatable
import org.dr460nf1r3.dragoneye.core.ui.state.message
import org.dr460nf1r3.dragoneye.core.ui.state.refusedText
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
    onRetry: () -> Unit,
    onConsume: () -> Unit,
) {
    val text = notice?.text(zone)
    val button = notice?.button()
    val currentOnAct by rememberUpdatedState(if (notice is SilenceNotice.Failed) onRetry else onUndo)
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
            val result = host.showSnackbar(text, actionLabel = button, duration = SnackbarDuration.Long)
            if (result == SnackbarResult.ActionPerformed) currentOnAct() else currentOnConsume()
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
            when (refused) {
                is RefusedChange.Extend -> error.refusedText(stringResource(R.string.silences_not_extended))
                is RefusedChange.End -> error.refusedText(stringResource(R.string.silences_not_ended))
                is RefusedChange.Undo -> error.undoText()
            }
        }
    }

// An undo can have two writes, so it is not sure that nothing was changed.
@Composable
@ReadOnlyComposable
private fun StackError.undoText(): String =
    if (this == StackError.AnswerLost) {
        refusedText(title = "")
    } else {
        stringResource(R.string.silences_not_undone, message().title, message().explanation)
    }

@Composable
@ReadOnlyComposable
private fun SilenceNotice.button(): String? =
    if (this is SilenceNotice.Failed) {
        stringResource(R.string.silences_retry).takeIf { error.isWriteRepeatable }
    } else {
        stringResource(R.string.silences_undo)
    }
