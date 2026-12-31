package org.dr460nf1r3.dragoneye.core.auth.session

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.dr460nf1r3.dragoneye.core.auth.LoginRequest
import org.dr460nf1r3.dragoneye.core.auth.LoginResult
import org.dr460nf1r3.dragoneye.core.auth.SessionEnding
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.auth.credential.PasswordCredential
import org.dr460nf1r3.dragoneye.core.auth.credential.Secret
import org.dr460nf1r3.dragoneye.core.auth.credential.ServiceAccountToken
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.then

/** The sessions of all login methods, which are in one encrypted file. */
internal class VaultSessions(
    private val vault: SessionVault,
    private val revocation: Revocation,
    private val browserLogin: BrowserLogin,
    private val directLogin: DirectLogin,
    private val ending: SessionEnding,
) : Sessions {
    override fun state(profile: ProfileId): Flow<SessionState> =
        vault.logins.map { it.stateOf(profile) }.distinctUntilChanged()

    override suspend fun beginLogin(profile: Profile): Outcome<LoginRequest> = browserLogin.begin(profile)

    override suspend fun isExpected(callback: String): Boolean = browserLogin.isExpected(callback)

    override suspend fun completeLogin(callback: String): LoginResult = browserLogin.complete(callback)

    override suspend fun signIn(
        profile: Profile,
        userName: String,
        password: String,
    ): LoginResult = directLogin.signIn(profile, PasswordCredential(userName, Secret(password)))

    override suspend fun signInWithToken(
        profile: Profile,
        token: String,
    ): LoginResult =
        ServiceAccountToken.parse(token)?.let { directLogin.signIn(profile, it) } ?: LoginResult.WrongCredentials

    override suspend fun signOut(profile: ProfileId): Outcome<Unit> = end(profile, known = sessionOf(profile))

    override suspend fun <T> signOutWith(
        profile: ProfileId,
        change: suspend () -> Outcome<T>,
    ): Outcome<T> =
        withContext(NonCancellable) {
            val known = sessionOf(profile)
            change().also { if (it is Outcome.Success) end(profile, known) }
        }

    private suspend fun sessionOf(profile: ProfileId): StoredSession? =
        (vault.read() as? Outcome.Success)?.run { value.sessions[profile] }

    // The file can have a newer token than the known login. It has none if a request ended the login in the meantime.
    private suspend fun end(
        profile: ProfileId,
        known: StoredSession?,
    ): Outcome<Unit> {
        var session = known
        val end =
            ending.end(profile) {
                vault.delete(profile).then { deleted ->
                    session = deleted ?: session
                    Outcome.Success(Unit)
                }
            }
        session?.let { revocation.revoke(it) }
        return end
    }
}

private fun StoredLogins?.stateOf(profile: ProfileId): SessionState =
    if (this == null) {
        SessionState.Unreadable
    } else {
        sessions[profile]?.let { SessionState.SignedIn(it.user) } ?: SessionState.SignedOut
    }
