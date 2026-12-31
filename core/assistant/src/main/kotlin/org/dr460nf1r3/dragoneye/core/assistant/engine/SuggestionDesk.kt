package org.dr460nf1r3.dragoneye.core.assistant.engine

import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.assistant.Moments
import org.dr460nf1r3.dragoneye.core.assistant.chat.Chat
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
import java.util.concurrent.atomic.AtomicBoolean

/** Does what the user taps on the card of a suggestion. */
internal class SuggestionDesk(
    private val services: ChatServices,
    private val actions: SuggestedActions,
    private val conversation: Conversation,
    private val moments: Moments,
) {
    /**
     * Carries the suggestion out, or only checks it again if it is too old. With [isSecond], the user confirmed the
     * number of alerts, which only counts after the app asked for it.
     */
    suspend fun confirm(
        chat: Chat,
        id: SuggestionId,
        isSecond: Boolean,
    ) = settle(
        chat = chat,
        id = id,
        isPossible = { if (isSecond) it is SuggestionStatus.NeedsConfirmation else it is SuggestionStatus.Open },
    ) { profile, taken ->
        if (taken.isFresh(moments.now())) {
            actions.carryOut(profile, taken, isSecond)
        } else {
            actions.check(profile, taken.action)
        }
    }

    /** Writes nothing. The user sees the new values and confirms again. */
    suspend fun check(
        chat: Chat,
        id: SuggestionId,
    ) = settle(chat, id, isPossible = { it is SuggestionStatus.Open }) { profile, taken ->
        actions.check(profile, taken.action)
    }

    private suspend fun settle(
        chat: Chat,
        id: SuggestionId,
        isPossible: (SuggestionStatus) -> Boolean,
        work: suspend (Profile, Suggestion) -> ActionResult,
    ) {
        val taken = take(chat, id, isPossible) ?: return
        val hasStarted = AtomicBoolean()
        val result =
            services.own.whileOwned(chat.profile) {
                ifPermitted(chat) { profile ->
                    hasStarted.set(true)
                    work(profile, taken).toEnd()
                }
            }
        val end = result ?: if (hasStarted.get()) UNKNOWN else refused(SuggestionStatus.Reason.OTHER_PROFILE)
        change(chat, id) { suggestion ->
            suggestion.copy(
                status = end.status,
                checkedAt = if (end.isChecked) moments.now() else suggestion.checkedAt,
                alerts = end.alerts ?: suggestion.alerts,
            )
        }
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
    ) {
        change(chat, id) { if (it.status.isWaiting) it.copy(status = status) else it }
    }

    // Null if the status is another one.
    private suspend fun take(
        chat: Chat,
        id: SuggestionId,
        isPossible: (SuggestionStatus) -> Boolean,
    ): Suggestion? = conversation.take(chat.id, id, isPossible)?.takeIf { isPossible(it.status) }

    private suspend fun change(
        chat: Chat,
        id: SuggestionId,
        change: (Suggestion) -> Suggestion,
    ) = conversation.changeSuggestion(chat.id, id, change)

    private suspend fun takeBack(undo: SuggestionUndo): Outcome<Unit> =
        services.own.current()?.let { actions.takeBack(it, undo) } ?: Outcome.Failure(StackError.SignedOut)

    private suspend fun ifPermitted(
        chat: Chat,
        work: suspend (Profile) -> End,
    ): End {
        val profile = services.own.current()?.takeIf { it.id == chat.profile }
        val access =
            services.settings
                .choice(chat.profile)
                .first()
                .access
        return when {
            profile == null -> refused(SuggestionStatus.Reason.OTHER_PROFILE)
            !access.hasSuggestions -> refused(SuggestionStatus.Reason.READ_ONLY)
            else -> work(profile)
        }
    }

    private fun ActionResult.toEnd(): End =
        when (this) {
            is ActionResult.Done -> {
                End(SuggestionStatus.Done(undo))
            }

            is ActionResult.Renewed -> {
                End(SuggestionStatus.Open(isRenewed = true), alerts, isChecked = true)
            }

            is ActionResult.NeedsConfirmation -> {
                End(SuggestionStatus.NeedsConfirmation(alerts, refusal), alerts, isChecked = true)
            }

            ActionResult.Outdated -> {
                refused(SuggestionStatus.Reason.OUTDATED)
            }

            is ActionResult.Failed -> {
                End(error.toStatus())
            }
        }

    private fun refused(reason: SuggestionStatus.Reason) = End(SuggestionStatus.Refused(reason))

    private data class End(
        val status: SuggestionStatus,
        val alerts: Int? = null,
        /** False if the app knows nothing new, so an old suggestion stays old. */
        val isChecked: Boolean = false,
    )

    private companion object {
        /** The write was on its way when another profile followed. */
        val UNKNOWN = End(SuggestionStatus.Failed())
    }
}
