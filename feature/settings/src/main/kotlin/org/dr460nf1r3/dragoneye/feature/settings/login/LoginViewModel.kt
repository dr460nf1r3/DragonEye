package org.dr460nf1r3.dragoneye.feature.settings.login

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.auth.LoginRequest
import org.dr460nf1r3.dragoneye.core.auth.LoginResult
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import javax.inject.Inject

private const val PROFILE_IN_BROWSER = "profile in browser"

/**
 * One login at a time, for the whole activity. Android can end the app while the browser is open, so the profile of the
 * login is in the saved state.
 */
@HiltViewModel
class LoginViewModel
    @Inject
    constructor(
        private val sessions: Sessions,
        private val savedState: SavedStateHandle,
    ) : ViewModel() {
        private val browserRequests = Channel<LoginRequest>(Channel.CONFLATED)
        private var profile = savedState.get<String>(PROFILE_IN_BROWSER)?.let(::ProfileId)
        private val mutableState = MutableStateFlow(savedLogin())
        private var step: Job? = null

        val state: StateFlow<LoginState> = mutableState.asStateFlow()

        /** The activity opens each request in a browser. */
        val requests: Flow<LoginRequest> = browserRequests.receiveAsFlow()

        /**
         * Opens the browser for an OIDC profile. The other login methods have a form, so this only hides the end of the
         * last login.
         */
        fun start(profile: Profile) {
            if (profile.login is LoginMethod.Oidc) startInBrowser(profile) else consumeEnd()
        }

        private fun startInBrowser(profile: Profile) {
            step?.cancel()
            this.profile = profile.id
            mutableState.value = LoginState.Running(profile.id, LoginStep.DISCOVERY)
            step =
                viewModelScope.launch {
                    when (val request = sessions.beginLogin(profile)) {
                        is Outcome.Success -> openBrowser(profile.id, request.value)
                        is Outcome.Failure -> end(LoginResult.Failed(request.error))
                    }
                }
        }

        /** The [credentials] only live as long as this call. */
        fun signIn(
            profile: Profile,
            credentials: Credentials,
        ) {
            step?.cancel()
            this.profile = profile.id
            mutableState.value = LoginState.Running(profile.id, LoginStep.CREDENTIALS)
            step = viewModelScope.launch { end(sessions.signIn(profile, credentials)) }
        }

        /**
         * Takes the redirect. The browser and the intent filter can both deliver it. Any app and web page can send one
         * too, so a login that runs ignores a redirect that is not for it.
         */
        fun complete(redirect: String) {
            viewModelScope.launch {
                if (sessions.isExpected(redirect) || state.value !is LoginState.Running) {
                    step?.cancel()
                    profile?.let { mutableState.value = LoginState.Running(it, LoginStep.COMPLETION) }
                    step = viewModelScope.launch { end(sessions.completeLogin(redirect)) }
                }
            }
        }

        /** A browser without Auth Tab reports this too when the redirect opens the app, so a later redirect wins. */
        fun cancel() {
            if (isBrowserOpen()) end(LoginResult.Cancelled)
        }

        fun reportMissingBrowser() {
            savedState.remove<String>(PROFILE_IN_BROWSER)
            mutableState.value = LoginState.NoBrowser(profile)
        }

        /** Hides the end of the last login. */
        fun consumeEnd() {
            if (mutableState.value !is LoginState.Running) mutableState.value = LoginState.Idle
        }

        private suspend fun openBrowser(
            profile: ProfileId,
            request: LoginRequest,
        ) {
            savedState[PROFILE_IN_BROWSER] = profile.value
            mutableState.value = LoginState.Running(profile, LoginStep.BROWSER)
            browserRequests.send(request)
        }

        private fun end(result: LoginResult) {
            savedState.remove<String>(PROFILE_IN_BROWSER)
            mutableState.value = LoginState.Ended(profile, result)
        }

        private fun isBrowserOpen(): Boolean = (state.value as? LoginState.Running)?.step == LoginStep.BROWSER

        private fun savedLogin(): LoginState =
            profile?.let { LoginState.Running(it, LoginStep.BROWSER) } ?: LoginState.Idle
    }

internal suspend fun Sessions.signIn(
    profile: Profile,
    credentials: Credentials,
): LoginResult =
    when (credentials) {
        is Credentials.UserPassword -> {
            signIn(profile, userName = credentials.userName, password = credentials.password)
        }

        is Credentials.ServiceAccountToken -> {
            signInWithToken(profile, credentials.token)
        }
    }
