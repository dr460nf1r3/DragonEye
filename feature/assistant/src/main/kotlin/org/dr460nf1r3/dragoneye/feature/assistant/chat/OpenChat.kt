package org.dr460nf1r3.dragoneye.feature.assistant.chat

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.dr460nf1r3.dragoneye.core.assistant.chat.Chat
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatId
import org.dr460nf1r3.dragoneye.core.assistant.engine.ChatEngine
import org.dr460nf1r3.dragoneye.core.assistant.engine.ChatState

private const val CHAT = "chat"

internal val ChatEngine.openId: ChatId? get() = state.value.chat?.id

/** What happens to the chat of the [engine] without a tap in it. Each function runs as long as the view model. */
internal class OpenChat(
    private val engine: ChatEngine,
    private val kept: Flow<List<Chat>>,
) {
    private val id: Flow<ChatId?> = engine.state.map { it.chat?.id }.distinctUntilChanged()

    /**
     * Opens the chat of before the end of the process again. The [saved] state only has its ID, because the text of a
     * chat must not be in a file without encryption.
     */
    suspend fun restore(saved: SavedStateHandle) {
        val before = saved.get<String>(CHAT)
        val chat = before?.let { kept.first().find { chat -> chat.id.value == it } }
        if (chat != null && engine.state.value == ChatState()) engine.open(chat)
    }

    /** Call [restore] before, because this writes the chat that is open now. */
    suspend fun remember(saved: SavedStateHandle) = id.collect { saved[CHAT] = it?.value }

    /** The settings can delete all chats while one is open. A chat that the phone never kept stays. */
    suspend fun closeAfterDeletion() {
        var known: ChatId? = null
        combine(id, kept, ::Pair).collect { (id, chats) ->
            val isKept = chats.any { it.id == id }
            val isOpen = id != null && id == engine.openId
            if (isOpen && id == known && !isKept) engine.startNew()
            known = id.takeIf { isKept }
        }
    }
}
