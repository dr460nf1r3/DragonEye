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
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId

/** Each profile starts signed out. The test sets the state that a completed login has with [setState]. */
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
    val callbacks = mutableListOf<String>()

    fun setState(
        profile: ProfileId,
        state: SessionState,
    ) {
        states.update { it + (profile to state) }
    }

    override fun state(profile: ProfileId): Flow<SessionState> =
        states.map { it[profile] ?: SessionState.SignedOut }.distinctUntilChanged()

    override suspend fun beginLogin(profile: Profile): Outcome<LoginRequest> = loginRequest

    override suspend fun completeLogin(callback: String): LoginResult {
        callbacks += callback
        return loginResult
    }

    override suspend fun signOut(profile: ProfileId) {
        setState(profile, SessionState.SignedOut)
    }
}
