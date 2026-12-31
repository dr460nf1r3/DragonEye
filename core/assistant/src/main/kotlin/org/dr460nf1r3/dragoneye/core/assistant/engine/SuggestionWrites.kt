package org.dr460nf1r3.dragoneye.core.assistant.engine

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatId
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestionId
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestionStatus
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.current

/** The writes of the forms that started with the values of a suggestion. The chat does not have to be open. */
public class SuggestionWrites(
    private val services: ChatServices,
    /** A write goes on in it after the end of the form, so it must be a scope of the process. */
    private val scope: CoroutineScope,
) {
    // One that the form changed before can be saved again, because the form is still open with other values.
    private val SuggestionStatus?.isSent: Boolean
        get() = this is SuggestionStatus.Running || this is SuggestionStatus.Done || this is SuggestionStatus.Failed

    /**
     * Runs the [write] unless the suggestion was confirmed before, which fails with [StackError.AlreadyRequested].
     * While it runs, the user cannot confirm the suggestion. If it did not save anything, the suggestion is open again.
     */
    public suspend fun <T> write(
        chat: ChatId,
        id: SuggestionId,
        isSaved: (T) -> Boolean,
        write: suspend () -> Outcome<T>,
    ): Outcome<T> {
        val result =
            scope.async {
                services.threads.calculate {
                    val before = conversationOf(chat).take(chat, id) { it.isWaiting }?.status
                    when {
                        before.isSent -> {
                            Outcome.Failure(StackError.AlreadyRequested)
                        }

                        before?.isWaiting == true -> {
                            runAndSettle(chat = chat, id = id, isSaved = isSaved, write = write)
                        }

                        else -> {
                            runOwned(write) ?: SIGNED_OUT
                        }
                    }
                }
            }
        return result.await()
    }

    private suspend fun <T> runAndSettle(
        chat: ChatId,
        id: SuggestionId,
        isSaved: (T) -> Boolean,
        write: suspend () -> Outcome<T>,
    ): Outcome<T> {
        val outcome = runOwned(write)
        val status =
            when (outcome) {
                is Outcome.Success -> if (isSaved(outcome.value)) SuggestionStatus.Changed else SuggestionStatus.Open()
                is Outcome.Failure -> outcome.error.toStatus()
                null -> SuggestionStatus.Failed()
            }
        conversationOf(chat).changeSuggestion(chat, id) { it.copy(status = status) }
        return outcome ?: SIGNED_OUT
    }

    private suspend fun <T> runOwned(write: suspend () -> Outcome<T>): Outcome<T>? =
        services.own.current()?.let { services.own.whileOwned(it.id, write) }

    // The user can open or leave the chat while the write runs, so each change looks for it again.
    private fun conversationOf(chat: ChatId): Conversation =
        services.open.find(chat) ?: Conversation(ChatCopies(services))

    private companion object {
        val SIGNED_OUT = Outcome.Failure(StackError.SignedOut)
    }
}
