package org.dr460nf1r3.dragoneye.core.assistant.engine

import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.assistant.Moments
import org.dr460nf1r3.dragoneye.core.assistant.chat.Chat
import org.dr460nf1r3.dragoneye.core.assistant.connection.Access
import org.dr460nf1r3.dragoneye.core.assistant.suggest.ActionResult
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestedActions
import org.dr460nf1r3.dragoneye.core.assistant.suggest.Suggestion
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestionId
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestionStatus
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestionUndo
import org.dr460nf1r3.dragoneye.core.assistant.suggest.isFresh
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.current
import java.util.concurrent.atomic.AtomicReference

/** Does what the user taps on the card of a suggestion. */
internal class SuggestionDesk(
    private val services: ChatServices,
    private val actions: SuggestedActions,
    private val conversation: Conversation,
    private val moments: Moments,
) {
    private val SuggestionStatus.isWaiting: Boolean
        get() = this is SuggestionStatus.Open || this is SuggestionStatus.NeedsConfirmation

    /**
     * Carries the suggestion out. With [isSecond], the user confirmed the number of alerts, which only counts after the
     * app asked for it.
     */
    suspend fun confirm(
        chat: Chat,
        id: SuggestionId,
        isSecond: Boolean,
    ) {
        val taken =
            take(chat, id) { status ->
                if (isSecond) status is SuggestionStatus.NeedsConfirmation else status is SuggestionStatus.Open
            } ?: return
        val end =
            services.own.whileOwned(chat.profile) { carryOut(chat, taken, isSecond) }
                ?: refused(SuggestionStatus.Reason.OTHER_PROFILE)
        change(chat, id) { it.copy(status = end.status, checkedAt = moments.now(), alerts = end.alerts ?: it.alerts) }
    }

    suspend fun takeBack(
        chat: Chat,
        id: SuggestionId,
    ) {
        val taken = take(chat, id) { (it as? SuggestionStatus.Done)?.undo != null } ?: return
        val done = taken.status as? SuggestionStatus.Done
        val undo = done?.undo ?: return
        val outcome = services.own.whileOwned(chat.profile) { takeBack(undo) }
        val status =
            when (outcome) {
                is Outcome.Success -> SuggestionStatus.Undone
                is Outcome.Failure -> done.copy(undoError = outcome.error)
                null -> done.copy(undoError = StackError.SignedOut)
            }
        change(chat, id) { it.copy(status = status) }
    }

    /** Sets a status that needs no write. A suggestion that is done or that runs stays. */
    suspend fun set(
        chat: Chat,
        id: SuggestionId,
        status: SuggestionStatus,
    ) = change(chat, id) { if (it.status.isWaiting) it.copy(status = status) else it }

    // Marks the suggestion as running, which only one of two taps can do. Null if its status is another one.
    private suspend fun take(
        chat: Chat,
        id: SuggestionId,
        isPossible: (SuggestionStatus) -> Boolean,
    ): Suggestion? {
        val taken = AtomicReference<Suggestion?>()
        change(chat, id) { suggestion ->
            val isFree = isPossible(suggestion.status)
            taken.set(suggestion.takeIf { isFree })
            if (isFree) suggestion.copy(status = SuggestionStatus.Running) else suggestion
        }
        return taken.get()
    }

    private suspend fun change(
        chat: Chat,
        id: SuggestionId,
        change: (Suggestion) -> Suggestion,
    ) = conversation.change(chat.id) { it.withSuggestion(id, change) }

    private suspend fun takeBack(undo: SuggestionUndo): Outcome<Unit> =
        services.own.current()?.let { actions.takeBack(it, undo) } ?: Outcome.Failure(StackError.SignedOut)

    private suspend fun carryOut(
        chat: Chat,
        suggestion: Suggestion,
        isSecond: Boolean,
    ): End {
        val profile = services.own.current()?.takeIf { it.id == chat.profile }
        val access =
            services.settings
                .choice(chat.profile)
                .first()
                .access
        return when {
            profile == null -> refused(SuggestionStatus.Reason.OTHER_PROFILE)
            access != Access.SUGGEST_CHANGES -> refused(SuggestionStatus.Reason.READ_ONLY)
            !suggestion.isFresh(moments.now()) -> renew(profile, suggestion)
            else -> actions.carryOut(profile, suggestion.action, isSecond).toEnd()
        }
    }

    // Writes nothing. The user sees the new number and confirms again.
    private suspend fun renew(
        profile: Profile,
        suggestion: Suggestion,
    ): End =
        when (val count = actions.count(profile, suggestion.action)) {
            is Outcome.Success -> End(SuggestionStatus.Open(isRenewed = true), count.value)
            is Outcome.Failure -> End(SuggestionStatus.Open(error = count.error))
        }

    // The user can repeat a write that surely had no effect.
    private fun ActionResult.toEnd(): End =
        when (this) {
            is ActionResult.Done -> {
                End(SuggestionStatus.Done(undo))
            }

            is ActionResult.NeedsConfirmation -> {
                End(SuggestionStatus.NeedsConfirmation(alerts, refusal), alerts)
            }

            ActionResult.Outdated -> {
                refused(SuggestionStatus.Reason.OUTDATED)
            }

            is ActionResult.Failed -> {
                val isUnknown = error == StackError.AnswerLost
                End(if (isUnknown) SuggestionStatus.Failed(error) else SuggestionStatus.Open(error = error))
            }
        }

    private fun refused(reason: SuggestionStatus.Reason) = End(SuggestionStatus.Refused(reason))

    private data class End(
        val status: SuggestionStatus,
        val alerts: Int? = null,
    )
}
