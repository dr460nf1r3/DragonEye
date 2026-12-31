package org.dr460nf1r3.dragoneye.feature.assistant.chat.turn

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.assistant.engine.ChatProblem
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.ui.button.FirstButton
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeCard
import org.dr460nf1r3.dragoneye.feature.assistant.R
import org.dr460nf1r3.dragoneye.feature.assistant.chat.ChatActions
import org.dr460nf1r3.dragoneye.core.ui.R as Common

/** Why the app sent nothing. The field has the question again. */
@Composable
internal fun ProblemCard(
    problem: ChatProblem,
    actions: ChatActions,
    modifier: Modifier = Modifier,
) {
    val isOff = problem == ChatProblem.OFF
    NoticeCard(
        severity = Severity.WARNING,
        title = stringResource(problem.title),
        explanation = stringResource(problem.hint),
        modifier = modifier,
    ) {
        FirstButton(
            text = stringResource(if (isOff) Common.string.ui_open_settings else R.string.assistant_chat_new),
            onClick = if (isOff) actions.onSettings else actions.onNew,
        )
    }
}

@get:StringRes
private val ChatProblem.title: Int
    get() =
        when (this) {
            ChatProblem.NO_PROFILE -> R.string.assistant_chat_no_profile
            ChatProblem.OFF -> R.string.assistant_chat_is_off
            ChatProblem.CONNECTION_CHANGED -> R.string.assistant_chat_changed
        }

@get:StringRes
private val ChatProblem.hint: Int
    get() =
        when (this) {
            ChatProblem.NO_PROFILE -> R.string.assistant_chat_no_profile_hint
            ChatProblem.OFF -> R.string.assistant_chat_is_off_hint
            ChatProblem.CONNECTION_CHANGED -> R.string.assistant_chat_changed_hint
        }
