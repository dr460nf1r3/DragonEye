package org.dr460nf1r3.dragoneye.feature.alerts.action

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.ui.silence.ManyAlertsDialog
import org.dr460nf1r3.dragoneye.core.ui.time.ShownTime

/** Everything that a screen shows about its actions: the sheet, the question and the result with the undo. */
@Composable
internal fun ActionFeedback(
    state: ActionState,
    snackbars: SnackbarHostState,
    time: ShownTime,
    onEvent: (ActionEvent) -> Unit,
    onSignIn: (ProfileId) -> Unit,
    onEditNewSilence: (ProfileId, Fingerprint) -> Unit,
) {
    Notice(state = state, snackbars = snackbars, time = time, onEvent = onEvent, onSignIn = onSignIn)
    state.question?.let { question ->
        ManyAlertsDialog(
            alerts = question.submission.alerts,
            refusal = question.submission.refusal,
            onConfirm = { onEvent(question.confirm) },
            onCancel = { onEvent(ActionEvent.Cancel) },
        )
    }
    state.choice?.let { choice ->
        SilenceSheet(
            choice = choice,
            zone = time.zone,
            onSilence = { end, comment -> onEvent(choice.start(end, comment)) },
            onEdit = { profile, fingerprint ->
                onEvent(ActionEvent.Cancel)
                onEditNewSilence(profile, fingerprint)
            },
            onCancel = { onEvent(ActionEvent.Cancel) },
        )
    }
}

@Composable
private fun Notice(
    state: ActionState,
    snackbars: SnackbarHostState,
    time: ShownTime,
    onEvent: (ActionEvent) -> Unit,
    onSignIn: (ProfileId) -> Unit,
) {
    val notice = state.notice
    val text = notice?.text(time).orEmpty()
    val button = notice?.button()
    val haptics = LocalHapticFeedback.current
    val currentOnEvent by rememberUpdatedState(onEvent)
    val currentOnSignIn by rememberUpdatedState(onSignIn)
    LaunchedEffect(state.count, notice) {
        if (notice != null) {
            haptics.performHapticFeedback(notice.haptic)
            val result =
                snackbars.showSnackbar(
                    message = text,
                    actionLabel = button,
                    withDismissAction = notice.haptic == HapticFeedbackType.Reject,
                    duration = SnackbarDuration.Long,
                )
            currentOnEvent(ActionEvent.Shown(notice))
            if (result == SnackbarResult.ActionPerformed) {
                notice.signedOut?.let { currentOnSignIn(it.id) } ?: currentOnEvent(notice.follow())
            }
        }
    }
}

private val ActionNotice.haptic: HapticFeedbackType
    get() =
        when (this) {
            is ActionNotice.Done, ActionNotice.Undone -> HapticFeedbackType.Confirm

            is ActionNotice.DoneEach -> if (failed.isEmpty()) HapticFeedbackType.Confirm else HapticFeedbackType.Reject

            is ActionNotice.Failed,
            is ActionNotice.UndoFailed,
            is ActionNotice.UndoEachFailed,
            is ActionNotice.Refused,
            -> HapticFeedbackType.Reject
        }

// What the button does if nobody must sign in first.
private fun ActionNotice.follow(): ActionEvent =
    if (this is ActionNotice.Failed) ActionEvent.Retry(attempt) else ActionEvent.TakeBack(this)
