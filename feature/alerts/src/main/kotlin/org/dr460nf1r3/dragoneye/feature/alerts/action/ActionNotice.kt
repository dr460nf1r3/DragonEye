package org.dr460nf1r3.dragoneye.feature.alerts.action

import org.dr460nf1r3.dragoneye.core.alerts.PlacedSilence
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import java.time.Instant

/** The result of an action, which the screen shows one time. */
internal sealed interface ActionNotice {
    data class Done(
        val attempt: Attempt,
        /** The alerts that the new silence matches. It can be more than the user chose. */
        val alerts: Int,
        val end: Instant?,
        val undo: Undo,
    ) : ActionNotice

    data class Failed(
        val attempt: Attempt,
        val error: StackError,
    ) : ActionNotice

    data class Refused(
        val reason: Reason,
    ) : ActionNotice

    data object Undone : ActionNotice

    data class UndoFailed(
        val from: Profile,
        val undo: Undo,
        val error: StackError,
    ) : ActionNotice

    /** The end of an action for a selection. The alerts in [failed] have no silence, so they stay selected. */
    data class DoneEach(
        val action: AlertAction.NewSilence,
        /** The alerts that the new silences match. */
        val alerts: Int,
        /** The first of the silences ends then. Null if there is none. */
        val end: Instant?,
        val placed: List<SelectedAction.Placed>,
        val failed: List<SelectedAction.Failed>,
    ) : ActionNotice

    /** The silences in [left] are still there. */
    data class UndoEachFailed(
        val left: List<PlacedSilence>,
        val error: StackError,
    ) : ActionNotice

    /** The profiles whose servers have a change that the user can take back. */
    val changed: List<Profile>
        get() =
            when (this) {
                is Done -> listOf(attempt.profile)
                is UndoFailed -> listOf(from)
                is DoneEach -> placed.map { it.silence.profile }
                is UndoEachFailed -> left.map { it.profile }
                is Failed, is Refused, Undone -> emptyList()
            }

    /** The profile that must sign in before the user can repeat the action. */
    val signedOut: Profile?
        get() =
            when (this) {
                is Failed -> attempt.profile.takeIf { error == StackError.SignedOut }
                is UndoFailed -> from.takeIf { error == StackError.SignedOut }
                is DoneEach -> failed.find { placed.isEmpty() && it.error == StackError.SignedOut }?.profile
                is UndoEachFailed -> left.first().profile.takeIf { error == StackError.SignedOut }
                is Done, is Refused, Undone -> null
            }

    /** True if the server has the change or can have it, so only its lists show the state. */
    val isChangePossible: Boolean
        get() =
            when (this) {
                is Done, Undone -> true
                is Failed -> error == StackError.AnswerLost
                is UndoFailed -> error == StackError.AnswerLost
                is DoneEach -> placed.isNotEmpty() || failed.any { it.error == StackError.AnswerLost }
                is UndoEachFailed -> true
                is Refused -> false
            }

    enum class Reason { NO_COMMON_LABEL, ENDS_TOO_EARLY }
}
