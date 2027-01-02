package org.dr460nf1r3.dragoneye.core.assistant.engine

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update
import org.dr460nf1r3.dragoneye.core.assistant.chat.Chat
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatId
import java.util.concurrent.atomic.AtomicInteger

/** The chat on the screen, and each one before it until it is saved. Without [copies], it is only in memory. */
internal class Conversation(
    private val copies: ChatCopies? = null,
) {
    private val states = MutableStateFlow(ChatState())
    private val runs = AtomicInteger()

    // Its lock also guards the switch to another chat.
    private val left = mutableMapOf<ChatId, Chat>()

    val state: StateFlow<ChatState> = states.asStateFlow()

    /** The number of a new answer. Null if one runs. */
    fun begin(): Int? {
        val run = runs.incrementAndGet()
        states.update { if (it.isRunning) it else it.copy(run = run, problem = null, unsent = null) }
        return run.takeIf { states.value.run == it }
    }

    /** A change of the answer with the number [run]. It has no effect after a stop, also if it comes late. */
    fun changeDuring(
        run: Int,
        change: (Chat) -> Chat,
    ) {
        states.update { if (it.run == run) it.copy(chat = it.chat?.let(change)) else it }
    }

    fun start(
        run: Int,
        chat: Chat,
    ) {
        states.update { if (it.run == run) it.copy(chat = chat) else it }
    }

    /** With a [problem], the app sent nothing. */
    fun end(
        run: Int,
        problem: ChatProblem? = null,
        unsent: String? = null,
    ) {
        states.update { if (it.run == run) it.copy(run = null, problem = problem, unsent = unsent) else it }
    }

    /** Ends the answer that runs. */
    fun stop() {
        states.update { if (it.isRunning) it.copy(chat = it.chat?.stopped(), run = null) else it }
    }

    /** The chat of before stays in memory until its last state is in the store. */
    fun show(chat: Chat?) {
        synchronized(left) {
            val shown = chat?.let { left.remove(it.id) ?: it }
            val before = states.getAndUpdate { ChatState(shown) }.chat
            if (before != null) left[before.id] = before
        }
        if (chat != null) copies?.markStored(chat.id)
    }

    /** Forgets everything, because the owner of the profile is gone. */
    fun close(run: Int) {
        states.update { if (it.run == run) ChatState(problem = ChatProblem.NO_PROFILE) else it }
    }

    /** Changes the chat also if the screen shows another one by now. The result is the chat of before. */
    suspend fun change(
        id: ChatId,
        change: (Chat) -> Chat,
    ): Chat? = changeHere(id, change)?.also { save(id) } ?: copies?.change(id, change)

    suspend fun save(id: ChatId? = states.value.chat?.id) {
        val saved = copies?.save { id?.let(::find) }
        synchronized(left) { if (saved != null && left[saved.id] === saved) left -= saved.id }
    }

    fun find(id: ChatId): Chat? = synchronized(left) { states.value.chat?.takeIf { it.id == id } ?: left[id] }

    private fun changeHere(
        id: ChatId,
        change: (Chat) -> Chat,
    ): Chat? =
        synchronized(left) {
            val state = states.getAndUpdate { if (it.chat?.id == id) it.copy(chat = change(it.chat)) else it }
            state.chat?.takeIf { it.id == id } ?: left[id]?.also { left[id] = change(it) }
        }
}
