package org.dr460nf1r3.dragoneye.feature.assistant.chat

import org.dr460nf1r3.dragoneye.core.assistant.chat.Chat
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatSetup
import org.dr460nf1r3.dragoneye.core.assistant.connection.Access
import org.dr460nf1r3.dragoneye.feature.assistant.serverName

/** The settings of now. */
internal data class ChatChoice(
    /** What a new chat starts with. Null while the assistant is off. */
    val model: ChatModel? = null,
    val access: Access = Access.READ_ONLY,
    val areChatsKept: Boolean = true,
)

/** A chat keeps its model. A lower access applies at once, and a higher one only to the next chat. */
internal fun ChatChoice.modelOf(chat: Chat?): ChatModel? = chat?.run { setup.toModel(highest = access) } ?: model

private fun ChatSetup.toModel(highest: Access) =
    ChatModel(
        name = connection.model,
        server = serverName(connection.address),
        access = minOf(a = access, b = highest),
    )
