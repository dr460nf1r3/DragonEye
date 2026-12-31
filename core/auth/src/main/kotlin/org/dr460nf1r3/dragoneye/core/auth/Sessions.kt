package org.dr460nf1r3.dragoneye.core.auth

import kotlinx.coroutines.flow.Flow
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId

public interface Sessions {
    public fun state(profile: ProfileId): Flow<SessionState>

    /**
     * Only for a profile with an OIDC login. Stores the pending login before it returns, so the login survives the end
     * of the process.
     */
    public suspend fun beginLogin(profile: Profile): Outcome<LoginRequest>

    /**
     * Whether the redirect URI belongs to the pending login, or to the last one if no login is pending. Any app and web
     * page can send a redirect, so ask this before a redirect stops a login that runs.
     */
    public suspend fun isExpected(callback: String): Boolean

    /** Takes the complete redirect URI. Two calls with the same URI give the same result. */
    public suspend fun completeLogin(callback: String): LoginResult

    /** Only for a profile with a password login. Grafana checks the password before the app stores it. */
    public suspend fun signIn(
        profile: Profile,
        userName: String,
        password: String,
    ): LoginResult

    /** Only for a profile with a service account. Grafana checks the token before the app stores it. */
    public suspend fun signInWithToken(
        profile: Profile,
        token: String,
    ): LoginResult

    /**
     * Deletes what the app stored, also the token of the relay, and revokes the tokens of an OIDC login. A password or
     * the token of a service account stays valid. The user deletes such a token in Grafana.
     *
     * A failure says that this phone could not delete the login. The session ends nevertheless, and the app deletes the
     * login later. A server that does not answer is no failure.
     */
    public suspend fun signOut(profile: ProfileId): Outcome<Unit>

    /**
     * The [signOut] for a [change] of the profile that its login does not survive, for example another address. The
     * result is the one of the [change]. A failure keeps the login, because nothing is different then. After a success,
     * the login never comes back, also if the phone or the server cannot end it yet.
     */
    public suspend fun <T> signOutWith(
        profile: ProfileId,
        change: suspend () -> Outcome<T>,
    ): Outcome<T>
}
