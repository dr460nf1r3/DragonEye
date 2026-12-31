package org.dr460nf1r3.dragoneye.feature.alerts.action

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

    /** The one whose server got the action. Null if none got it. */
    val profile: Profile?
        get() =
            when (this) {
                is Done -> attempt.profile
                is Failed -> attempt.profile
                is UndoFailed -> from
                is Refused, Undone -> null
            }

    /** True if the server has the change or can have it, so only its lists show the state. */
    val isChangePossible: Boolean
        get() =
            when (this) {
                is Done, Undone -> true
                is Failed -> error == StackError.AnswerLost
                is UndoFailed -> error == StackError.AnswerLost
                is Refused -> false
            }

    enum class Reason { NO_COMMON_LABEL, ENDS_TOO_EARLY }
}
