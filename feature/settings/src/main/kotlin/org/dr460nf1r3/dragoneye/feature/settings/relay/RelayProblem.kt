package org.dr460nf1r3.dragoneye.feature.settings.relay

import org.dr460nf1r3.dragoneye.core.model.StackError

/** Why the app cannot use the relay of a profile that it already stored. */
sealed interface RelayProblem : RelayState {
    /**
     * The app did not save the token that the user pasted. It can still have an older one for the same relay, which
     * must not take the place of the new one.
     */
    sealed interface NotSaved : RelayProblem

    data object NotAToken : NotSaved

    data class TokenNotSaved(
        val error: StackError,
    ) : NotSaved

    data object MissingToken : RelayProblem

    /** The app does not keep a token that the relay refuses. */
    data object RefusedToken : RelayProblem

    /** The token of an earlier relay is still on the phone. */
    data class TokenNotDeleted(
        val error: StackError,
    ) : RelayProblem

    /** The token is saved, but the relay did not answer. */
    data class Failed(
        val error: StackError,
    ) : RelayProblem
}
