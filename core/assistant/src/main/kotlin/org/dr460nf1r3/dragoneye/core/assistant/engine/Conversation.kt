package org.dr460nf1r3.dragoneye.core.assistant.engine

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.dr460nf1r3.dragoneye.core.assistant.chat.Chat
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatId
import org.dr460nf1r3.dragoneye.core.model.current
import java.util.concurrent.atomic.AtomicInteger

/** The chat on the screen and its copy in the store. */
internal class Conversation(
    private val services: ChatServices,
) {
    private val states = MutableStateFlow(ChatState())
    private val runs = AtomicInteger()
    private val saving = Mutex()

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

    fun show(chat: Chat?) {
        states.value = ChatState(chat)
    }

    /** Forgets everything, because the owner of the profile is gone. */
    fun close(run: Int) {
        states.update { if (it.run == run) ChatState(problem = ChatProblem.NO_PROFILE) else it }
    }

    /** Changes the chat also if the screen shows another one by now. */
    suspend fun change(
        id: ChatId,
        change: (Chat) -> Chat,
    ) {
        states.update { if (it.chat?.id == id) it.copy(chat = change(it.chat)) else it }
        if (states.value.chat?.id == id) save() else changeKept(id, change)
    }

    /** Writes the newest state, so two calls at the same time cannot bring an older one back. */
    suspend fun save() {
        saving.withLock {
            val chat = states.value.chat ?: return
            if (isKept(chat)) services.chats.save(chat)
        }
    }

    private suspend fun changeKept(
        id: ChatId,
        change: (Chat) -> Chat,
    ) {
        saving.withLock {
            val profile = services.own.current() ?: return
            val kept = services.chats.chats(profile.id).first()
            kept.find { it.id == id }?.let { services.chats.save(change(it)) }
        }
    }

    private suspend fun isKept(chat: Chat): Boolean {
        val profile = services.own.current()
        return profile?.id == chat.profile &&
            services.settings
                .choice(chat.profile)
                .first()
                .areChatsKept
    }
}
