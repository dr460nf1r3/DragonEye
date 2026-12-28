package org.dr460nf1r3.dragoneye.core.auth.session

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.dr460nf1r3.dragoneye.core.auth.LoginRequest
import org.dr460nf1r3.dragoneye.core.auth.LoginResult
import org.dr460nf1r3.dragoneye.core.auth.SessionEnding
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.auth.credential.OidcTokens
import org.dr460nf1r3.dragoneye.core.auth.credential.PasswordCredential
import org.dr460nf1r3.dragoneye.core.auth.credential.Secret
import org.dr460nf1r3.dragoneye.core.auth.credential.ServiceAccountToken
import org.dr460nf1r3.dragoneye.core.auth.oidc.OidcServer
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId

/** The sessions of all login methods, which are in one encrypted file. */
internal class VaultSessions(
    private val vault: SessionVault,
    private val server: OidcServer,
    private val browserLogin: BrowserLogin,
    private val directLogin: DirectLogin,
    private val ending: SessionEnding,
    private val logger: Logger,
) : Sessions {
    override fun state(profile: ProfileId): Flow<SessionState> =
        vault.logins
            .map { logins ->
                if (logins == null) {
                    SessionState.Unreadable
                } else {
                    logins.sessions[profile]?.let { SessionState.SignedIn(it.user) } ?: SessionState.SignedOut
                }
            }.distinctUntilChanged()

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

    override suspend fun signOut(profile: ProfileId): Outcome<Unit> {
        val session = (vault.read() as? Outcome.Success)?.run { value.sessions[profile] }
        val end = ending.end(profile) { vault.delete(profile) }
        session?.let { revoke(it) }
        return end
    }

    private suspend fun revoke(session: StoredSession) {
        val tokens = session.credential as? OidcTokens
        val revocation = tokens?.let { server.revoke(session.profile, it) }
        if (revocation is Outcome.Failure) {
            logger.warn("The server did not revoke the session: ${revocation.error}")
        }
    }
}
