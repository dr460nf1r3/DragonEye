package org.dr460nf1r3.dragoneye.core.assistant.chat

import org.dr460nf1r3.dragoneye.core.assistant.AssistantLimits

/** The list after the [chat] was saved. The chat that nobody saved for the longest time makes room. */
public fun List<Chat>.withSaved(chat: Chat): List<Chat> =
    (listOf(chat) + filterNot { it.id == chat.id }).take(AssistantLimits.KEPT_CHATS)
