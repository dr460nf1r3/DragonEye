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
import org.dr460nf1r3.dragoneye.core.model.StackError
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
            onConfirm = { onEvent(ActionEvent.Confirm(question.attempt)) },
            onCancel = { onEvent(ActionEvent.Cancel) },
        )
    }
    state.choice?.let { choice ->
        SilenceSheet(
            choice = choice,
            zone = time.zone,
            onSilence = { end, comment ->
                onEvent(ActionEvent.Start(choice.profile, AlertAction.SilenceAlerts(choice.alerts, end, comment)))
            },
            onEdit = { fingerprint ->
                onEvent(ActionEvent.Cancel)
                onEditNewSilence(choice.profile, fingerprint)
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
                notice.follow()?.let(currentOnEvent) ?: notice.profile?.let { currentOnSignIn(it.id) }
            }
        }
    }
}

private val ActionNotice.haptic: HapticFeedbackType
    get() =
        if (this is ActionNotice.Done || this == ActionNotice.Undone) {
            HapticFeedbackType.Confirm
        } else {
            HapticFeedbackType.Reject
        }

// What the button does. Null if the user must sign in first.
private fun ActionNotice.follow(): ActionEvent? =
    when (this) {
        is ActionNotice.Failed -> ActionEvent.Retry(attempt).takeIf { error != StackError.SignedOut }
        is ActionNotice.UndoFailed -> ActionEvent.TakeBack(this).takeIf { error != StackError.SignedOut }
        is ActionNotice.Done, is ActionNotice.Refused, ActionNotice.Undone -> ActionEvent.TakeBack(this)
    }
