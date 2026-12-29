package org.dr460nf1r3.dragoneye.feature.alerts.action

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.state.isWriteRepeatable
import org.dr460nf1r3.dragoneye.core.ui.state.refusedText
import org.dr460nf1r3.dragoneye.core.ui.time.ShownTime
import org.dr460nf1r3.dragoneye.core.ui.time.moment
import org.dr460nf1r3.dragoneye.feature.alerts.R

@Composable
internal fun ActionNotice.text(time: ShownTime): String =
    when (this) {
        is ActionNotice.Done -> text(time)
        is ActionNotice.Failed -> error.refusedText(stringResource(attempt.action.refusal))
        is ActionNotice.UndoFailed -> error.refusedText(stringResource(R.string.alerts_undo_failed))
        is ActionNotice.Refused -> stringResource(reason.text)
        ActionNotice.Undone -> stringResource(R.string.alerts_undone)
    }

@Composable
@ReadOnlyComposable
private fun ActionNotice.Done.text(time: ShownTime): String {
    val until = end?.let { time.moment(it) }.orEmpty()
    return when (attempt.action) {
        is AlertAction.Acknowledge -> {
            pluralStringResource(id = R.plurals.alerts_acknowledged, count = alerts, alerts, until)
        }

        is AlertAction.SilenceAlerts -> {
            pluralStringResource(id = R.plurals.alerts_silenced_done, count = alerts, alerts, until)
        }

        is AlertAction.Extend -> {
            stringResource(R.string.alerts_extended, until)
        }

        is AlertAction.EndSilence -> {
            stringResource(R.string.alerts_ended)
        }
    }
}

private val ActionNotice.Reason.text: Int
    get() =
        when (this) {
            ActionNotice.Reason.NO_COMMON_LABEL -> R.string.alerts_no_common_label
            ActionNotice.Reason.ENDS_TOO_EARLY -> R.string.alerts_ends_too_early
        }

private val AlertAction.refusal: Int
    get() =
        when (this) {
            is AlertAction.Acknowledge -> R.string.alerts_not_acknowledged
            is AlertAction.SilenceAlerts -> R.string.alerts_not_silenced
            is AlertAction.Extend -> R.string.alerts_not_extended
            is AlertAction.EndSilence -> R.string.alerts_not_ended
        }

/** The button of the notice. Null if the user can do nothing about it. */
@Composable
@ReadOnlyComposable
internal fun ActionNotice.button(): String? =
    when (this) {
        is ActionNotice.Done -> R.string.alerts_undo
        is ActionNotice.Failed -> error.solution
        is ActionNotice.UndoFailed -> error.solution
        is ActionNotice.Refused, ActionNotice.Undone -> null
    }?.let { stringResource(it) }

private val StackError.solution: Int?
    get() =
        if (this == StackError.SignedOut) {
            R.string.alerts_sign_in
        } else {
            R.string.alerts_retry.takeIf { isWriteRepeatable }
        }
