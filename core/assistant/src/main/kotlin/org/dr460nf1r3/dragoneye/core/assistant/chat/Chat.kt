package org.dr460nf1r3.dragoneye.core.assistant.chat

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelMessage
import org.dr460nf1r3.dragoneye.core.assistant.model.TokenUsage
import org.dr460nf1r3.dragoneye.core.model.InstantSerializer
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import java.time.Instant

/** A conversation about the stack of one [profile]. It belongs to the user of this profile. */
@Serializable
public data class Chat(
    val id: ChatId,
    val profile: ProfileId,
    @Serializable(InstantSerializer::class)
    val startedAt: Instant,
    /** The start of the first question. */
    val title: String,
    val setup: ChatSetup,
    /** What the model gets. The list only grows. */
    val messages: List<ModelMessage> = emptyList(),
    /** What the user sees. */
    val turns: List<ChatTurn> = emptyList(),
    /** The sum of all requests. Null if the server does not count. */
    val usage: TokenUsage? = null,
)
