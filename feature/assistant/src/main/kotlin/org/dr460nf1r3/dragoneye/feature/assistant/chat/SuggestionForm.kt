package org.dr460nf1r3.dragoneye.feature.assistant.chat

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatId
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestionId

/** A form that _Change_ opened. It has no text of the chat, so the key of a screen can have it. */
@Serializable
data class SuggestionForm(
    val chat: ChatId,
    val suggestion: SuggestionId,
)
