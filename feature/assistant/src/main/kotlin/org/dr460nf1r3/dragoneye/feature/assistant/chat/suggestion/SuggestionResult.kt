package org.dr460nf1r3.dragoneye.feature.assistant.chat.suggestion

import androidx.annotation.StringRes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.assistant.suggest.Suggestion
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestionStatus
import org.dr460nf1r3.dragoneye.core.assistant.suggest.isFresh
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.button.SecondButton
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorCard
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeCard
import org.dr460nf1r3.dragoneye.core.ui.state.message
import org.dr460nf1r3.dragoneye.core.ui.status.StatusText
import org.dr460nf1r3.dragoneye.core.ui.time.currentMinute
import org.dr460nf1r3.dragoneye.feature.assistant.R
import org.dr460nf1r3.dragoneye.core.ui.R as Common

private val MARK = 20.dp

/** What happened to the suggestion, or what the user must know before the tap. */
@Composable
internal fun SuggestionResult(
    suggestion: Suggestion,
    actions: SuggestionActions,
) {
    when (val status = suggestion.status) {
        is SuggestionStatus.Open -> OpenNotes(status, isFresh = suggestion.isFresh(currentMinute()), actions.onSignIn)
        is SuggestionStatus.NeedsConfirmation -> Unit
        SuggestionStatus.Running -> Line(Severity.INFO, R.string.assistant_chat_working)
        is SuggestionStatus.Done -> Done(status, onUndo = { actions.onUndo(suggestion.id) }, actions.onSignIn)
        is SuggestionStatus.Failed -> UnknownResult(status.error)
        is SuggestionStatus.Refused -> Line(Severity.WARNING, status.reason.text)
        SuggestionStatus.Dismissed -> Line(Severity.NEUTRAL, R.string.assistant_chat_dismissed)
        SuggestionStatus.Changed -> Line(Severity.OK, R.string.assistant_chat_saved_changed)
        SuggestionStatus.Undone -> Line(Severity.NEUTRAL, R.string.assistant_chat_undone)
    }
}

@Composable
private fun OpenNotes(
    status: SuggestionStatus.Open,
    isFresh: Boolean,
    onSignIn: () -> Unit,
) {
    status.error?.let { Problem(it, onSignIn) }
    if (!isFresh) {
        Line(Severity.INFO, R.string.assistant_chat_is_old)
    } else if (status.isRenewed) {
        Line(Severity.INFO, R.string.assistant_chat_renewed)
    }
}

@Composable
private fun Done(
    status: SuggestionStatus.Done,
    onUndo: () -> Unit,
    onSignIn: () -> Unit,
) {
    Line(Severity.OK, R.string.assistant_chat_done)
    status.undoError?.let { error ->
        ErrorCard(
            error = error,
            onRetry = null,
            onSignIn = onSignIn,
            title = stringResource(R.string.assistant_chat_not_undone),
        )
    }
    if (status.undo != null) ChipRow { SecondButton(stringResource(R.string.assistant_chat_undo), onUndo) }
}

// The write surely had no effect, so the user can confirm again.
@Composable
private fun Problem(
    error: StackError,
    onSignIn: () -> Unit,
) {
    val message = error.message()
    ErrorCard(
        error = error,
        onRetry = null,
        onSignIn = onSignIn,
        explanation = stringResource(Common.string.ui_nothing_changed, message.title, message.explanation),
        title = stringResource(Common.string.ui_storage),
    )
}

@Composable
private fun UnknownResult(error: StackError?) {
    val isLost = error == null || error == StackError.AnswerLost
    NoticeCard(
        severity = Severity.WARNING,
        title = if (isLost) stringResource(R.string.assistant_chat_unknown) else error.message().title,
        explanation = if (isLost) stringResource(R.string.assistant_chat_unknown_hint) else error.message().explanation,
    )
}

@Composable
private fun Line(
    severity: Severity,
    @StringRes text: Int,
) {
    StatusText(
        severity = severity,
        text = stringResource(text),
        style = MaterialTheme.typography.bodyMedium,
        markSize = MARK,
        modifier = Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
    )
}

@get:StringRes
private val SuggestionStatus.Reason.text: Int
    get() =
        when (this) {
            SuggestionStatus.Reason.READ_ONLY -> R.string.assistant_chat_refused_read_only
            SuggestionStatus.Reason.OTHER_PROFILE -> R.string.assistant_chat_refused_profile
            SuggestionStatus.Reason.OUTDATED -> R.string.assistant_chat_refused_outdated
        }
