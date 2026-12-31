package org.dr460nf1r3.dragoneye.core.assistant.chat

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.assistant.connection.Access
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName

/** What a chat has from its start to its end. A new setting applies to the next chat. */
@Serializable
public data class ChatSetup(
    val connection: ChatConnection,
    /** The part of the user and the fixed part of the app. */
    val prompt: String,
    /** The access at the start. A suggestion also needs the access of now. */
    val access: Access,
    val tools: List<ToolName>,
)
