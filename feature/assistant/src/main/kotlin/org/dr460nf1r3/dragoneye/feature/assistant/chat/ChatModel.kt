package org.dr460nf1r3.dragoneye.feature.assistant.chat

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.assistant.connection.Access

/** The line above the field. The [access] is the one that counts for the next request. */
@Immutable
internal data class ChatModel(
    val name: String,
    val server: String,
    val access: Access,
)
