package org.dr460nf1r3.dragoneye.core.assistant.engine

import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatId
import org.dr460nf1r3.dragoneye.core.assistant.suggest.Suggestion
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestionId
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestionStatus
import org.dr460nf1r3.dragoneye.core.model.StackError

/** True if the user can still decide about the suggestion. */
internal val SuggestionStatus.isWaiting: Boolean
    get() = this is SuggestionStatus.Open || this is SuggestionStatus.NeedsConfirmation

/** The result is the suggestion of before. Null if the chat or the suggestion does not exist. */
internal suspend fun Conversation.changeSuggestion(
    chat: ChatId,
    id: SuggestionId,
    change: (Suggestion) -> Suggestion,
): Suggestion? = change(chat) { it.withSuggestion(id, change) }?.suggestion(id)

/**
 * Marks the suggestion as running if its status [isPossible], which only one of two writes can do. The store has this
 * before the write starts, so the suggestion is not open again after the end of the process. The result is the
 * suggestion of before.
 */
internal suspend fun Conversation.take(
    chat: ChatId,
    id: SuggestionId,
    isPossible: (SuggestionStatus) -> Boolean,
): Suggestion? =
    changeSuggestion(chat, id) { if (isPossible(it.status)) it.copy(status = SuggestionStatus.Running) else it }

/** After a write that failed. The user can repeat it only if it surely had no effect. */
internal fun StackError.toStatus(): SuggestionStatus =
    if (this == StackError.AnswerLost) SuggestionStatus.Failed(this) else SuggestionStatus.Open(error = this)
