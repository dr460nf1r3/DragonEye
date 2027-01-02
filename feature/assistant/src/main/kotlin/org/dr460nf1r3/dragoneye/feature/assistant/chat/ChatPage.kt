package org.dr460nf1r3.dragoneye.feature.assistant.chat

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatId
import org.dr460nf1r3.dragoneye.core.assistant.prompt.ScreenContext
import org.dr460nf1r3.dragoneye.feature.assistant.chat.suggestion.SuggestionActions

/** What [ChatScreen] shows. */
@Stable
internal data class ChatPage(
    val state: ChatScreenState,
    val draft: TextFieldState,
    val actions: ChatActions,
)

@Composable
internal fun chatPage(
    context: ScreenContext,
    links: ChatLinks,
    viewModel: ChatViewModel,
): ChatPage {
    val session = viewModel.session
    val state by session.state.collectAsStateWithLifecycle()
    SideEffect { session.look(context) }
    val actions = remember(session, links, state.chat) { session.actions(links, state.chat) }
    return ChatPage(state = state, draft = session.questions.draft, actions = actions)
}

/** The taps on the cards belong to the [chat] of the screen, because the engine can have another one already. */
internal fun ChatSession.actions(
    links: ChatLinks,
    chat: ChatId?,
): ChatActions =
    ChatActions(
        onSend = questions::send,
        onAsk = questions::ask,
        onStop = this::stop,
        onTryAgain = this::tryAgain,
        onContinue = this::continueAnswer,
        onRemoveContext = this::removeContext,
        onNew = this::startNew,
        onOpenChat = this::open,
        onDeleteChat = this::delete,
        onOpen = links.onOpen,
        onSettings = links.onSettings,
        suggestions = if (chat == null) SuggestionActions() else suggestionActions(links, chat),
    )

private fun ChatSession.suggestionActions(
    links: ChatLinks,
    chat: ChatId,
): SuggestionActions =
    SuggestionActions(
        onConfirm = { suggestions.confirm(chat, it) },
        onCheck = { suggestions.check(chat, it) },
        onConfirmMany = { suggestions.confirmMany(chat, it) },
        onCancelMany = { suggestions.cancelConfirmation(chat, it) },
        onDismiss = { suggestions.dismiss(chat, it) },
        onChange = { links.onChange(SuggestionForm(chat, it.id), it.action) },
        onUndo = { suggestions.undo(chat, it) },
        onSignIn = links.onSignIn,
    )
