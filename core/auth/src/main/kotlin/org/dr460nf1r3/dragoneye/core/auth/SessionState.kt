package org.dr460nf1r3.dragoneye.core.auth

public sealed interface SessionState {
    public data object SignedOut : SessionState

    public data class SignedIn(
        val user: UserIdentity,
    ) : SessionState
}
