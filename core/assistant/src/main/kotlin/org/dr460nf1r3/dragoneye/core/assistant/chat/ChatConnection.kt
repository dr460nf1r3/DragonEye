package org.dr460nf1r3.dragoneye.core.assistant.chat

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.assistant.connection.ApiFormat
import org.dr460nf1r3.dragoneye.core.assistant.connection.ConnectionId
import org.dr460nf1r3.dragoneye.core.assistant.connection.ModelConnection

/** The model of a chat. It has no key, so no file with chats can have one. */
@Serializable
public data class ChatConnection(
    val id: ConnectionId,
    val format: ApiFormat,
    val address: String,
    val model: String,
)

internal fun ModelConnection.forChat(): ChatConnection =
    ChatConnection(id = id, format = format, address = address, model = model)

/**
 * The [stored] connection with the model of the chat. Null if it has another server or format now. The key of the new
 * server must not go to the old one, and another format cannot read the messages.
 */
internal fun ChatConnection.with(stored: ModelConnection): ModelConnection? =
    stored
        .copy(model = model)
        .takeIf { it.forChat() == this }
