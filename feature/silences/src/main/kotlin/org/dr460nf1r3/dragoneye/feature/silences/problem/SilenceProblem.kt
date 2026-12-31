package org.dr460nf1r3.dragoneye.feature.silences.problem

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError

/** A write that did not succeed, or whose result nobody knows, after its screen closed. */
@Immutable
data class SilenceProblem(
    val profile: Profile,
    /** The value of `ProfileOwners` for the user who gave the order. */
    val owner: String,
    val write: Write,
    val reason: Reason,
) {
    enum class Write { SAVE, EXTEND, END, UNDO }

    sealed interface Reason {
        data class Failed(
            val error: StackError,
        ) : Reason

        /** The silence matches so many [alerts] that the app saves it only after a confirmation. */
        data class Unconfirmed(
            val alerts: Int,
        ) : Reason
    }
}
