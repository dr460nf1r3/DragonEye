package org.dr460nf1r3.dragoneye.feature.settings.relay

import org.dr460nf1r3.dragoneye.core.model.StackError

/** Why the app cannot use the relay of a profile that it already stored. */
sealed interface RelayProblem {
    data object MissingToken : RelayProblem

    /** The app does not keep a token that the relay refuses. */
    data object RefusedToken : RelayProblem

    data object NotAToken : RelayProblem

    /** The phone can still have an older token for the same relay, so this one must stay in the field. */
    data class TokenNotSaved(
        val error: StackError,
    ) : RelayProblem

    data class Failed(
        val error: StackError,
    ) : RelayProblem
}
