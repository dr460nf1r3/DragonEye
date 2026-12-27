package org.dr460nf1r3.dragoneye.core.auth

import org.dr460nf1r3.dragoneye.core.model.StackError

public sealed interface LoginResult {
    public data object SignedIn : LoginResult

    /** The user closed the browser. */
    public data object Cancelled : LoginResult

    /** The server refused the login and gave the OAuth error [code]. */
    public data class Denied(
        val code: String,
    ) : LoginResult

    /** Grafana refused the password or the token. */
    public data object WrongCredentials : LoginResult

    /** The redirect does not belong to the login that the app started. */
    public data object StateMismatch : LoginResult

    public data class Failed(
        val error: StackError,
    ) : LoginResult
}
