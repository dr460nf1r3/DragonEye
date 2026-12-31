package org.dr460nf1r3.dragoneye.testing.fakes

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import org.dr460nf1r3.dragoneye.core.auth.LoginRequest
import org.dr460nf1r3.dragoneye.core.auth.LoginResult
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError

/**
 * Each profile starts signed out. The test sets the state that a completed login has with [setState]. As in the app, a
 * call for another login method than the one of the profile fails.
 */
class FakeSessions : Sessions {
    private val states = MutableStateFlow(emptyMap<ProfileId, SessionState>())

    var loginRequest: Outcome<LoginRequest> =
        Outcome.Success(
            LoginRequest(
                authorizationUrl = "https://auth.example.org/authorize",
                redirectScheme = "org.dr460nf1r3.dragoneye",
            ),
        )
    var loginResult: LoginResult = LoginResult.SignedIn

    /** The session ends nevertheless, as in the app. */
    var signOutError: StackError? = null
    val callbacks = mutableListOf<String>()

    /** The user name and the password of each login with a password. */
    val passwordLogins = mutableListOf<Pair<String, String>>()
    val tokenLogins = mutableListOf<String>()

    fun setState(
        profile: ProfileId,
        state: SessionState,
    ) {
        states.update { it + (profile to state) }
    }

    override fun state(profile: ProfileId): Flow<SessionState> =
        states.map { it[profile] ?: SessionState.SignedOut }.distinctUntilChanged()

    override suspend fun beginLogin(profile: Profile): Outcome<LoginRequest> =
        if (profile.login is LoginMethod.Oidc) loginRequest else Outcome.Failure(OTHER_LOGIN_METHOD)

    override suspend fun isExpected(callback: String): Boolean = loginResult != LoginResult.StateMismatch

    override suspend fun completeLogin(callback: String): LoginResult {
        callbacks += callback
        return loginResult
    }

    override suspend fun signIn(
        profile: Profile,
        userName: String,
        password: String,
    ): LoginResult {
        passwordLogins += userName to password
        return resultFor(profile, LoginMethod.Password)
    }

    override suspend fun signInWithToken(
        profile: Profile,
        token: String,
    ): LoginResult {
        tokenLogins += token
        return resultFor(profile, LoginMethod.ServiceAccount)
    }

    override suspend fun signOut(profile: ProfileId): Outcome<Unit> =
        signOutError.orElse {}.also { setState(profile, SessionState.SignedOut) }

    override suspend fun <T> signOutWith(
        profile: ProfileId,
        change: suspend () -> Outcome<T>,
    ): Outcome<T> = change().also { if (it is Outcome.Success) signOut(profile) }

    private fun resultFor(
        profile: Profile,
        method: LoginMethod,
    ): LoginResult = if (profile.login == method) loginResult else LoginResult.Failed(OTHER_LOGIN_METHOD)

    private companion object {
        val OTHER_LOGIN_METHOD = StackError.Malformed("The profile has another login method")
    }
}
