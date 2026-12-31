package org.dr460nf1r3.dragoneye.feature.assistant.chat.turn

import android.content.ClipData
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.assistant.chat.TurnEnd
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelFailure
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.model.visibleText
import org.dr460nf1r3.dragoneye.core.ui.button.EdgeTextButton
import org.dr460nf1r3.dragoneye.core.ui.button.FirstButton
import org.dr460nf1r3.dragoneye.core.ui.button.NoticeButton
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeCard
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.assistant.R
import org.dr460nf1r3.dragoneye.feature.assistant.chat.ChatActions
import org.dr460nf1r3.dragoneye.feature.assistant.failure.FailureCard
import org.dr460nf1r3.dragoneye.core.ui.R as Common

/** What the user can do after an answer. Only the last one of a chat can go on. */
@Composable
internal fun AnswerEnd(
    answer: String,
    end: TurnEnd,
    canGoOn: Boolean,
    actions: ChatActions,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap), modifier = modifier) {
        if (answer.isNotBlank()) CopyButton(answer)
        when (end) {
            TurnEnd.Completed -> Unit
            TurnEnd.Stopped -> StoppedCard(actions.onTryAgain.takeIf { canGoOn })
            TurnEnd.LimitReached -> LimitCard(actions.onContinue.takeIf { canGoOn })
            TurnEnd.Incomplete -> IncompleteCard(actions.onContinue.takeIf { canGoOn })
            is TurnEnd.Failed -> FailedCard(end.failure, actions.takeIf { canGoOn })
        }
    }
}

@Composable
private fun CopyButton(answer: String) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val shown = remember(answer) { visibleText(answer) }
    EdgeTextButton(
        text = stringResource(R.string.assistant_chat_copy),
        onClick = {
            scope.launch { clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(null, shown))) }
        },
    )
}

@Composable
private fun StoppedCard(onTryAgain: (() -> Unit)?) =
    EndCard(
        title = R.string.assistant_chat_stopped,
        hint = R.string.assistant_chat_stopped_hint,
        button = Common.string.ui_retry,
        onClick = onTryAgain,
    )

@Composable
private fun LimitCard(onContinue: (() -> Unit)?) =
    EndCard(
        title = R.string.assistant_chat_limit,
        hint = R.string.assistant_chat_limit_hint,
        button = R.string.assistant_chat_continue,
        onClick = onContinue,
    )

@Composable
private fun IncompleteCard(onContinue: (() -> Unit)?) =
    EndCard(
        title = R.string.assistant_chat_incomplete,
        hint = R.string.assistant_chat_incomplete_hint,
        button = R.string.assistant_chat_continue,
        onClick = onContinue,
    )

@Composable
private fun EndCard(
    @StringRes title: Int,
    @StringRes hint: Int,
    @StringRes button: Int,
    onClick: (() -> Unit)?,
) {
    NoticeCard(
        severity = Severity.INFO,
        title = stringResource(title),
        explanation = stringResource(hint),
        content = onClick?.let { { FirstButton(stringResource(button), it) } },
    )
}

// A chat that is too long stays too long, and a wrong key needs the settings.
@Composable
private fun FailedCard(
    failure: ModelFailure,
    actions: ChatActions?,
) {
    FailureCard(failure) {
        if (actions != null) {
            ChipRow {
                if (failure == ModelFailure.ConversationTooLong) {
                    FirstButton(stringResource(R.string.assistant_chat_new), actions.onNew)
                } else {
                    FirstButton(stringResource(Common.string.ui_retry), actions.onTryAgain)
                }
                if (failure.isInSettings) {
                    NoticeButton(stringResource(Common.string.ui_open_settings), actions.onSettings)
                }
            }
        }
    }
}

private val ModelFailure.isInSettings: Boolean
    get() =
        when (this) {
            ModelFailure.KeyRefused,
            is ModelFailure.NotFound,
            ModelFailure.NoTools,
            ModelFailure.Redirected,
            ModelFailure.Unreadable,
            ModelFailure.UntrustedCertificate,
            -> true

            ModelFailure.ConversationTooLong,
            ModelFailure.Interrupted,
            is ModelFailure.LimitReached,
            is ModelFailure.Refused,
            is ModelFailure.Server,
            ModelFailure.Unreachable,
            -> false
        }
