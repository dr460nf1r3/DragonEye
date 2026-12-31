package org.dr460nf1r3.dragoneye.feature.assistant.overview

import org.dr460nf1r3.dragoneye.core.model.StackError

/** The result of an action that the page does not show in another way. */
internal sealed interface AssistantNotice {
    data object ChatsDeleted : AssistantNotice

    data class Failed(
        val error: StackError,
    ) : AssistantNotice
}
