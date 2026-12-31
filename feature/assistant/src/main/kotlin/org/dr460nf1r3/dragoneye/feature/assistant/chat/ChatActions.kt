package org.dr460nf1r3.dragoneye.feature.assistant.chat

import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatId
import org.dr460nf1r3.dragoneye.core.assistant.tool.StepTarget
import org.dr460nf1r3.dragoneye.feature.assistant.chat.suggestion.SuggestionActions

internal data class ChatActions(
    /** Sends the text of the field. */
    val onSend: () -> Unit = {},
    /** Sends one of the first questions. */
    val onAsk: (String) -> Unit = {},
    val onStop: () -> Unit = {},
    val onTryAgain: () -> Unit = {},
    val onContinue: () -> Unit = {},
    val onRemoveContext: () -> Unit = {},
    val onNew: () -> Unit = {},
    val onOpenChat: (ChatId) -> Unit = {},
    val onDeleteChat: (ChatId) -> Unit = {},
    val onOpen: (StepTarget) -> Unit = {},
    val onSettings: () -> Unit = {},
    val suggestions: SuggestionActions = SuggestionActions(),
)
