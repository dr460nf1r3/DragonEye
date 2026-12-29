package org.dr460nf1r3.dragoneye.core.auth.session

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.dr460nf1r3.dragoneye.core.auth.LoginRequest
import org.dr460nf1r3.dragoneye.core.auth.LoginResult
import org.dr460nf1r3.dragoneye.core.auth.credential.OidcTokens
import org.dr460nf1r3.dragoneye.core.auth.credential.Secret
import org.dr460nf1r3.dragoneye.core.auth.credential.toTokens
import org.dr460nf1r3.dragoneye.core.auth.http.GrafanaServer
import org.dr460nf1r3.dragoneye.core.auth.oidc.LoginRedirect
import org.dr460nf1r3.dragoneye.core.auth.oidc.OidcServer
import org.dr460nf1r3.dragoneye.core.auth.oidc.PendingLogin
import org.dr460nf1r3.dragoneye.core.auth.oidc.addressAt
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.REDIRECT_SCHEME
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.then
import java.time.Clock

/**
 * The browser and the intent filter can both deliver the same redirect, also after a restart of the app. The file
 * keeps the result of the last redirect for this. A failure is only in memory, so a restart gives it another attempt.
 */
internal class BrowserLogin(
    private val vault: SessionVault,
    private val server: OidcServer,
    private val grafana: GrafanaServer,
    private val clock: Clock,
) {
    private val completion = Mutex()

    private var failure: Pair<String, LoginResult.Failed>? = null

    suspend fun begin(profile: Profile): Outcome<LoginRequest> =
        when (val client = profile.login) {
            is LoginMethod.Oidc -> begin(profile, client)
            LoginMethod.Password, LoginMethod.ServiceAccount -> Outcome.Failure(OTHER_LOGIN_METHOD)
        }

    private suspend fun begin(
        profile: Profile,
        client: LoginMethod.Oidc,
    ): Outcome<LoginRequest> =
        server.discovery.ask(profile, client).then { metadata ->
            val login =
                PendingLogin(
                    profile = profile,
                    client = client,
                    issuer = metadata.issuer,
                    hasIssuerInRedirect = metadata.hasIssuerInRedirect,
                )
            login.addressAt(metadata.authorization).then { address ->
                vault.update { it.copy(pending = login) }.then {
                    Outcome.Success(LoginRequest(authorizationUrl = address, redirectScheme = REDIRECT_SCHEME))
                }
            }
        }

    /** Also true if the phone cannot read what it expects. The user then sees the error of [complete]. */
    suspend fun isExpected(callback: String): Boolean =
        when (val logins = vault.read()) {
            is Outcome.Failure -> true
            is Outcome.Success -> logins.value.expects(callback)
        }

    private fun StoredLogins.expects(callback: String): Boolean =
        pending?.let { LoginRedirect.parse(callback)?.answers(it) ?: false }
            ?: (finished?.redirectDigest == Secret(callback).digest())

    suspend fun complete(callback: String): LoginResult {
        val digest = Secret(callback).digest()
        return completion.withLock {
            when (val logins = vault.read()) {
                is Outcome.Failure -> LoginResult.Failed(logins.error)
                is Outcome.Success -> complete(callback, digest, logins.value)
            }
        }
    }

    private suspend fun complete(
        callback: String,
        digest: String,
        logins: StoredLogins,
    ): LoginResult {
        val login = logins.pending
        val redirect = LoginRedirect.parse(callback)
        return earlierResult(digest, logins.finished)
            ?: if (login != null && redirect != null && redirect.answers(login)) {
                withContext(NonCancellable) { finish(login, redirect, digest) }
            } else {
                LoginResult.StateMismatch
            }
    }

    private fun earlierResult(
        digest: String,
        finished: FinishedLogin?,
    ): LoginResult? =
        if (finished?.redirectDigest == digest) {
            finished.deniedCode?.let(LoginResult::Denied) ?: LoginResult.SignedIn
        } else {
            failure?.takeIf { it.first == digest }?.second
        }

    private suspend fun finish(
        login: PendingLogin,
        redirect: LoginRedirect,
        digest: String,
    ): LoginResult {
        val code = redirect.code
        val refusal = redirect.error
        val outcome =
            when {
                refusal != null -> {
                    saveUnlessSuperseded(login, FinishedLogin(digest, deniedCode = refusal), session = null)
                }

                code != null -> {
                    signIn(login, code, digest)
                }

                else -> {
                    Outcome.Failure(StackError.Malformed("The redirect has neither a code nor an error"))
                }
            }
        return when (outcome) {
            is Outcome.Success -> outcome.value
            is Outcome.Failure -> LoginResult.Failed(outcome.error).also { failure = digest to it }
        }
    }

    private suspend fun signIn(
        login: PendingLogin,
        code: Secret,
        digest: String,
    ): Outcome<LoginResult> =
        server.exchange(login, code).then { answer ->
            val now = clock.instant()
            server.identify(login, answer, now).then { user ->
                val tokens = answer.toTokens(login.client, now)
                if (tokens == null) {
                    Outcome.Failure(StackError.Malformed("The provider gave no token for Grafana"))
                } else {
                    introduce(login.profile, tokens)
                    val session = StoredSession(login.profile, user, tokens)
                    saveUnlessSuperseded(login, FinishedLogin(digest, deniedCode = null), session)
                }
            }
        }

    // Grafana creates a new user at the first request and refuses all others at the same time, which could end the
    // session. The answer does not matter, because the code of the provider is used and the screens show an error.
    private suspend fun introduce(
        profile: Profile,
        tokens: OidcTokens,
    ) {
        grafana.call(profile, WHO_AM_I, tokens)
    }

    private suspend fun saveUnlessSuperseded(
        login: PendingLogin,
        end: FinishedLogin,
        session: StoredSession?,
    ): Outcome<LoginResult> {
        val saved =
            vault.update { logins ->
                if (logins.pending == login) {
                    val added = listOfNotNull(session).associateBy { it.profile.id }
                    logins.copy(sessions = logins.sessions + added, pending = null, finished = end)
                } else {
                    logins
                }
            }
        return saved.then { logins ->
            Outcome.Success(earlierResult(end.redirectDigest, logins.finished) ?: LoginResult.StateMismatch)
        }
    }
}
