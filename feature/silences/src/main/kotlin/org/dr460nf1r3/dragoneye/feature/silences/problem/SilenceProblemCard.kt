package org.dr460nf1r3.dragoneye.feature.silences.problem

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.button.NoticeButton
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeCard
import org.dr460nf1r3.dragoneye.core.ui.state.message
import org.dr460nf1r3.dragoneye.core.ui.state.refusedMessage
import org.dr460nf1r3.dragoneye.core.ui.state.severity
import org.dr460nf1r3.dragoneye.feature.silences.R
import org.dr460nf1r3.dragoneye.feature.silences.problem.SilenceProblem.Reason
import org.dr460nf1r3.dragoneye.feature.silences.problem.SilenceProblem.Write

/** The message about a write whose screen is closed. It names the profile if the user [isOtherProfile] now. */
@Composable
fun SilenceProblemCard(
    problem: SilenceProblem,
    isOtherProfile: Boolean,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reason = problem.reason
    val explanation = problem.explanation()
    NoticeCard(
        severity = if (reason is Reason.Failed) reason.error.severity else Severity.WARNING,
        title = problem.title(),
        explanation =
            if (isOtherProfile) {
                stringResource(R.string.silences_late_profile, problem.profile.name, explanation)
            } else {
                explanation
            },
        modifier = modifier,
    ) {
        NoticeButton(stringResource(R.string.silences_late_close), onClose)
    }
}

@Composable
@ReadOnlyComposable
private fun SilenceProblem.title(): String =
    stringResource(
        if (reason == Reason.Failed(StackError.AnswerLost)) R.string.silences_late_no_answer else write.refusal,
    )

// An undo can have two writes, so it does not say that nothing was changed.
@Composable
@ReadOnlyComposable
private fun SilenceProblem.explanation(): String =
    when (reason) {
        is Reason.Unconfirmed -> {
            pluralStringResource(id = R.plurals.silences_late_unconfirmed, count = reason.alerts, reason.alerts)
        }

        is Reason.Failed -> {
            if (write == Write.UNDO && reason.error != StackError.AnswerLost) {
                reason.error.message().run { stringResource(R.string.silences_late_undo_reason, title, explanation) }
            } else {
                reason.error.refusedMessage(title = "").explanation
            }
        }
    }

private val Write.refusal: Int
    @StringRes get() =
        when (this) {
            Write.SAVE -> R.string.silences_late_not_saved
            Write.EXTEND -> R.string.silences_late_not_extended
            Write.END -> R.string.silences_late_not_ended
            Write.UNDO -> R.string.silences_late_not_undone
        }
