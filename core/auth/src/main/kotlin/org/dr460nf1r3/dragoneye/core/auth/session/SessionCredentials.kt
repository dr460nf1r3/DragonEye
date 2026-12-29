package org.dr460nf1r3.dragoneye.core.auth.session

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.dr460nf1r3.dragoneye.core.auth.credential.Credential
import org.dr460nf1r3.dragoneye.core.auth.credential.OidcTokens
import org.dr460nf1r3.dragoneye.core.auth.credential.PasswordCredential
import org.dr460nf1r3.dragoneye.core.auth.credential.ServiceAccountToken
import org.dr460nf1r3.dragoneye.core.auth.credential.renewed
import org.dr460nf1r3.dragoneye.core.auth.oidc.OidcServer
import org.dr460nf1r3.dragoneye.core.auth.oidc.TokenAnswer
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.then
import java.time.Clock
import java.util.concurrent.ConcurrentHashMap

/**
 * Gives the credential of a profile. When it does not work any more, this class renews it or ends the session.
 *
 * The server accepts a refresh token only once, so a profile never has two renewals at the same time. A call that
 * waited for the lock finds the token of the call before it. When a caller goes away, the server already replaced the
 * refresh token, so the renewal continues until its answer is in the file.
 */
internal class SessionCredentials(
    private val vault: SessionVault,
    private val server: OidcServer,
    private val clock: Clock,
    private val logger: Logger,
) {
    private val renewals = ConcurrentHashMap<ProfileId, Mutex>()

    suspend fun current(profile: Profile): Outcome<Credential> = credentialOf(profile) { it.isValidAt(clock.instant()) }

    /** Gives another credential than [refused], which the caller or a parallel call got before. */
    suspend fun replacing(
        refused: Credential,
        profile: Profile,
    ): Outcome<Credential> = credentialOf(profile) { it != refused }

    /** The login name of the session that works with this [profile], or null without one. */
    suspend fun userOf(profile: Profile): Outcome<String?> =
        vault.read().then { logins ->
            Outcome.Success(logins.sessions[profile.id]?.takeIf { it.isFor(profile) }?.login)
        }

    private suspend fun credentialOf(
        profile: Profile,
        isUsable: (Credential) -> Boolean,
    ): Outcome<Credential> =
        sessionOf(profile).then { session ->
            if (isUsable(session.credential)) Outcome.Success(session.credential) else renewOnce(profile, isUsable)
        }

    private suspend fun renewOnce(
        profile: Profile,
        isUsable: (Credential) -> Boolean,
    ): Outcome<Credential> =
        renewals.computeIfAbsent(profile.id) { Mutex() }.withLock {
            sessionOf(profile).then { session ->
                if (isUsable(session.credential)) Outcome.Success(session.credential) else renewOrEnd(session, profile)
            }
        }

    private suspend fun renewOrEnd(
        session: StoredSession,
        profile: Profile,
    ): Outcome<Credential> =
        when (val credential = session.credential) {
            is OidcTokens -> {
                if (credential.refreshToken == null) {
                    end(session, "the provider gave no refresh token")
                } else {
                    withContext(NonCancellable) {
                        val answer = server.refresh(profile, credential.client, credential.refreshToken)
                        keepRenewed(session, credential, answer)
                    }
                }
            }

            is PasswordCredential, is ServiceAccountToken -> {
                end(session, "Grafana refuses its credential")
            }
        }

    private suspend fun keepRenewed(
        session: StoredSession,
        tokens: OidcTokens,
        answer: Outcome<TokenAnswer>,
    ): Outcome<Credential> =
        when (answer) {
            is Outcome.Success -> {
                val renewed = tokens.renewed(answer.value, clock.instant())
                if (renewed == null) endWithoutIdentity(session) else replace(session, renewed)
            }

            is Outcome.Failure -> {
                logger.warn("The session of a profile was not renewed: ${answer.error}")
                if (answer == SIGNED_OUT) vault.replace(session, next = null)
                answer
            }
        }

    private suspend fun replace(
        session: StoredSession,
        renewed: OidcTokens,
    ): Outcome<Credential> =
        vault.replace(session, session.copy(credential = renewed)).then { logins ->
            logins.sessions[session.profile.id]?.let { Outcome.Success(it.credential) } ?: SIGNED_OUT
        }

    // The next refresh gives no usable token either. Only a new login helps, so the session ends.
    private suspend fun endWithoutIdentity(session: StoredSession): Outcome.Failure {
        end(session, "the renewal gave no valid ID token")
        return Outcome.Failure(
            StackError.Malformed("The provider gave no valid ID token when the app renewed the session"),
        )
    }

    private suspend fun sessionOf(profile: Profile): Outcome<StoredSession> =
        vault.read().then { logins ->
            val session = logins.sessions[profile.id]
            when {
                session == null -> SIGNED_OUT
                session.isFor(profile) -> Outcome.Success(session)
                else -> end(session, "its profile has another login or another Grafana")
            }
        }

    private suspend fun end(
        session: StoredSession,
        reason: String,
    ): Outcome.Failure {
        logger.info("The session ended because $reason")
        vault.replace(session, next = null)
        return SIGNED_OUT
    }

    private companion object {
        val SIGNED_OUT = Outcome.Failure(StackError.SignedOut)
    }
}
