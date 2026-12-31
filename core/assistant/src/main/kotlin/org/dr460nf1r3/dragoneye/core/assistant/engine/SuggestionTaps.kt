package org.dr460nf1r3.dragoneye.core.assistant.engine

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.assistant.chat.Chat
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatId
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestionId
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestionStatus
import org.dr460nf1r3.dragoneye.core.dashboard.CalculationThreads

/**
 * The buttons of the suggestions in the chat of the screen. Each one goes on after the end of the screen. The numbers
 * of the suggestions start again in each chat, so a tap names its chat.
 */
public class SuggestionTaps internal constructor(
    private val desk: SuggestionDesk,
    private val state: StateFlow<ChatState>,
    private val scope: CoroutineScope,
    private val threads: CalculationThreads,
) {
    /**
     * The tap on the button of an open suggestion. If the silence matches many alerts or more than the card says, or if
     * the suggestion is too old, the status says so and nothing is written.
     */
    public fun confirm(
        chat: ChatId,
        id: SuggestionId,
    ): Unit = onChat(chat) { desk.confirm(it, id, isSecond = false) }

    /** Reads again what an old suggestion is about. It never writes, so a double tap on it has no effect. */
    public fun check(
        chat: ChatId,
        id: SuggestionId,
    ): Unit = onChat(chat) { desk.check(it, id) }

    /** The answer to [SuggestionStatus.NeedsConfirmation], and it has no effect in another status. */
    public fun confirmMany(
        chat: ChatId,
        id: SuggestionId,
    ): Unit = onChat(chat) { desk.confirm(it, id, isSecond = true) }

    /** The user does not want to silence many alerts, and the card has its buttons again. */
    public fun cancelConfirmation(
        chat: ChatId,
        id: SuggestionId,
    ): Unit = onChat(chat) { desk.set(it, id, SuggestionStatus.Open()) }

    public fun dismiss(
        chat: ChatId,
        id: SuggestionId,
    ): Unit = onChat(chat) { desk.set(it, id, SuggestionStatus.Dismissed) }

    public fun undo(
        chat: ChatId,
        id: SuggestionId,
    ): Unit = onChat(chat) { desk.takeBack(it, id) }

    private fun onChat(
        id: ChatId,
        work: suspend (Chat) -> Unit,
    ) {
        val chat = state.value.chat?.takeIf { it.id == id } ?: return
        scope.launch { threads.calculate { work(chat) } }
    }
}
