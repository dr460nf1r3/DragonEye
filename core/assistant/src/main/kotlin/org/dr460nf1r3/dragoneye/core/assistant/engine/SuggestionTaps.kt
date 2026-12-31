package org.dr460nf1r3.dragoneye.core.assistant.engine

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.assistant.chat.Chat
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestionId
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestionStatus
import org.dr460nf1r3.dragoneye.core.dashboard.CalculationThreads

/** The buttons of the suggestions in the chat of the screen. Each one goes on after the end of the screen. */
public class SuggestionTaps internal constructor(
    private val desk: SuggestionDesk,
    private val state: StateFlow<ChatState>,
    private val scope: CoroutineScope,
    private val threads: CalculationThreads,
) {
    /**
     * The tap on the button of an open suggestion. If the silence matches many alerts, or if the suggestion is too old,
     * the status says so and nothing is written.
     */
    public fun confirm(id: SuggestionId): Unit = onChat { desk.confirm(it, id, isSecond = false) }

    /** The answer to [SuggestionStatus.NeedsConfirmation], and it has no effect in another status. */
    public fun confirmMany(id: SuggestionId): Unit = onChat { desk.confirm(it, id, isSecond = true) }

    /** The user does not want to silence many alerts, and the card has its buttons again. */
    public fun cancelConfirmation(id: SuggestionId): Unit = onChat { desk.set(it, id, SuggestionStatus.Open()) }

    public fun dismiss(id: SuggestionId): Unit = onChat { desk.set(it, id, SuggestionStatus.Dismissed) }

    /** Call it after the user saved the form that started with the values of the suggestion. */
    public fun markChanged(id: SuggestionId): Unit = onChat { desk.set(it, id, SuggestionStatus.Changed) }

    public fun undo(id: SuggestionId): Unit = onChat { desk.takeBack(it, id) }

    private fun onChat(work: suspend (Chat) -> Unit) {
        val chat = state.value.chat ?: return
        scope.launch { threads.calculate { work(chat) } }
    }
}
