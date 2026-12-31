package org.dr460nf1r3.dragoneye.core.assistant.engine

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatId
import java.util.concurrent.CopyOnWriteArrayList

/** The chats in the memory of all engines. The process has one, so a form finds the chat that opened it. */
public class OpenChats {
    private val conversations = CopyOnWriteArrayList<Conversation>()

    /** Until the end of the [scope]. */
    internal fun add(
        conversation: Conversation,
        scope: CoroutineScope,
    ) {
        conversations += conversation
        scope.coroutineContext[Job]?.invokeOnCompletion { conversations -= conversation }
    }

    internal fun find(id: ChatId): Conversation? = conversations.lastOrNull { it.find(id) != null }
}
