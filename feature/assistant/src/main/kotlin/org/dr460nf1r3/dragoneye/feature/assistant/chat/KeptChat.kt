package org.dr460nf1r3.dragoneye.feature.assistant.chat

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatId
import java.time.Instant

/** A row in the list of the chats. */
@Immutable
internal data class KeptChat(
    val id: ChatId,
    val title: String,
    val startedAt: Instant,
    val model: String,
)
