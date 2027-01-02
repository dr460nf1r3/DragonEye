package org.dr460nf1r3.dragoneye.feature.assistant.chat

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import org.dr460nf1r3.dragoneye.core.assistant.connection.Access
import org.dr460nf1r3.dragoneye.core.assistant.model.TokenUsage
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestionStatus
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoicePage
import org.dr460nf1r3.dragoneye.core.ui.layout.Menu
import org.dr460nf1r3.dragoneye.core.ui.layout.OverflowMenu
import org.dr460nf1r3.dragoneye.core.ui.silence.ManyAlertsDialog
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.assistant.R
import org.dr460nf1r3.dragoneye.feature.assistant.chat.kept.KeptChats
import org.dr460nf1r3.dragoneye.feature.assistant.chat.suggestion.SuggestionActions
import org.dr460nf1r3.dragoneye.core.ui.R as Common

/** The chat, or the list of the kept ones. The [draft] is the text of the field. */
@Composable
internal fun ChatScreen(
    state: ChatScreenState,
    draft: TextFieldState,
    actions: ChatActions,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isListOpen by rememberSaveable { mutableStateOf(false) }
    if (isListOpen) {
        KeptChats(
            state = state,
            onOpen = { chat ->
                isListOpen = false
                actions.onOpenChat(chat)
            },
            onDelete = actions.onDeleteChat,
            onBack = { isListOpen = false },
            onClose = onClose,
            modifier = modifier,
        )
    } else {
        ChoicePage(
            title = stringResource(Common.string.ui_assistant),
            onClose = onClose,
            modifier = modifier,
            action = { OverflowMenu(chatMenu(state, actions, onOpenList = { isListOpen = true })) },
        ) {
            Conversation(state, actions, Modifier.weight(1f))
            QuestionArea(state, draft, actions)
        }
    }
    ManyAlertsQuestion(state, actions.suggestions)
}

@Composable
@ReadOnlyComposable
private fun chatMenu(
    state: ChatScreenState,
    actions: ChatActions,
    onOpenList: () -> Unit,
): Menu {
    val chats =
        listOf(
            Menu.Entry(stringResource(R.string.assistant_chat_new), actions.onNew, icon = Common.drawable.ui_add),
            Menu.Entry(stringResource(R.string.assistant_chat_kept), onOpenList, icon = Common.drawable.ui_history),
            settingsEntry(actions),
        )
    return Menu(chats, listOfNotNull(tokensEntry(state)))
}

@Composable
@ReadOnlyComposable
internal fun settingsEntry(actions: ChatActions): Menu.Entry =
    Menu.Entry(
        label = stringResource(Common.string.ui_settings),
        onClick = actions.onSettings,
        icon = Common.drawable.ui_settings,
    )

/** What the open chat costs. Null before its first answer. */
@Composable
@ReadOnlyComposable
internal fun tokensEntry(state: ChatScreenState): Menu.Entry? =
    state.tokens?.let { tokens ->
        Menu.Entry(
            label = stringResource(R.string.assistant_chat_tokens),
            onClick = null,
            detail = sentAndReceived(tokens),
        )
    }

@Composable
@ReadOnlyComposable
private fun sentAndReceived(tokens: TokenUsage): String {
    val count = tokens.input.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    return pluralStringResource(
        id = R.plurals.assistant_chat_tokens_count,
        count = count,
        tokens.input,
        tokens.output,
    )
}

// Another action than the first tap, so a double tap does not confirm it.
@Composable
internal fun ManyAlertsQuestion(
    state: ChatScreenState,
    actions: SuggestionActions,
) {
    val asked = state.turns.flatMap { it.turn.suggestions }.find { it.status is SuggestionStatus.NeedsConfirmation }
    val status = asked?.status as? SuggestionStatus.NeedsConfirmation ?: return
    ManyAlertsDialog(
        alerts = status.alerts,
        refusal = status.refusal,
        onConfirm = { actions.onConfirmMany(asked.id) },
        onCancel = { actions.onCancelMany(asked.id) },
    )
}

@PreviewLightDark
@Composable
private fun ChatScreenPreview() {
    DragonEyeTheme(isMotionRemoved = false) {
        Surface {
            ChatScreen(
                state =
                    ChatScreenState(
                        ChatModel(name = "claude-opus", server = "models.example.org", access = Access.READ_ONLY),
                    ),
                draft = TextFieldState(),
                actions = ChatActions(),
                onClose = {},
            )
        }
    }
}
