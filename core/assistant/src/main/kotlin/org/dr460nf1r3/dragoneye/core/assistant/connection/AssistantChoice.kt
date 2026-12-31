package org.dr460nf1r3.dragoneye.core.assistant.connection

import kotlinx.serialization.Serializable

/** What the user chose for one profile. The default is an assistant that is off. */
@Serializable
public data class AssistantChoice(
    /** Null while the assistant is off. */
    val connection: ConnectionId? = null,
    val access: Access = Access.READ_ONLY,
    /** Null is the default prompt, so a new version of the app can improve it. */
    val prompt: String? = null,
    val areChatsKept: Boolean = true,
)
