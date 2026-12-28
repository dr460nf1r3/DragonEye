package org.dr460nf1r3.dragoneye.core.auth

public sealed interface SessionState {
    public data object SignedOut : SessionState

    /** The phone cannot read its logins at the moment, so nobody knows if there is one. It tries again by itself. */
    public data object Unreadable : SessionState

    public data class SignedIn(
        val user: UserIdentity,
    ) : SessionState
}
