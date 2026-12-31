package org.dr460nf1r3.dragoneye.core.assistant.engine

import org.dr460nf1r3.dragoneye.core.assistant.chat.Chat

/** Everything that the screen of a chat needs. */
public data class ChatState(
    /** Null before the first question. */
    val chat: Chat? = null,
    /** The number of the answer that runs, which each answer has for itself. Null if none runs. */
    val run: Int? = null,
    /** Null after the next request. */
    val problem: ChatProblem? = null,
    /** The question that the app did not send because of the [problem], so the field can have it again. */
    val unsent: String? = null,
) {
    /** The field is closed, and _Stop_ is in the place of _Send_. */
    val isRunning: Boolean
        get() = run != null
}
