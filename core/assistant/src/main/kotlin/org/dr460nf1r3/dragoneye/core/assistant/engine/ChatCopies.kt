package org.dr460nf1r3.dragoneye.core.assistant.engine

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.dr460nf1r3.dragoneye.core.assistant.chat.Chat
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatId
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.current
import java.util.concurrent.ConcurrentHashMap

/** The copies of the chats in the store, if the user wants to keep them. */
internal class ChatCopies(
    private val services: ChatServices,
) {
    private val saving = Mutex()
    private val stored = ConcurrentHashMap.newKeySet<ChatId>()

    /** The store has the chat with the [id], because the user chose it there. */
    fun markStored(id: ChatId) {
        stored += id
    }

    /** Asks for the [newest] state only when it is its turn, so two calls cannot bring an older one back. */
    suspend fun save(newest: () -> Chat?): Chat? =
        saving.withLock {
            val chat = newest()
            if (chat != null && isKept(chat)) write(chat)
            chat
        }

    /** The result is the chat of before. Null if the store does not have it. */
    suspend fun change(
        id: ChatId,
        change: (Chat) -> Chat,
    ): Chat? =
        saving.withLock {
            val changed = services.own.current()?.let { services.chats.update(it.id, id, change) }
            (changed as? Outcome.Success)?.value
        }

    // Only the first copy adds the chat, so one that is not there any more was deleted by the user and stays away.
    private suspend fun write(chat: Chat) {
        if (chat.id in stored) {
            services.chats.update(chat.profile, chat.id) { chat }
        } else if (services.chats.save(chat) is Outcome.Success) {
            stored += chat.id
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
