package org.dr460nf1r3.dragoneye.feature.settings.login

import org.dr460nf1r3.dragoneye.core.auth.LoginResult
import org.dr460nf1r3.dragoneye.core.model.ProfileId

sealed interface LoginState {
    data object Idle : LoginState

    data class Running(
        val profile: ProfileId,
        val step: LoginStep,
    ) : LoginState

    data class Ended(
        val profile: ProfileId?,
        val result: LoginResult,
    ) : LoginState

    data class NoBrowser(
        val profile: ProfileId?,
    ) : LoginState
}

internal fun LoginState.about(id: ProfileId): LoginState = if (isAbout(id)) this else LoginState.Idle

// An end without a known profile comes from a redirect after the system ended the app. Each profile shows it.
private fun LoginState.isAbout(id: ProfileId): Boolean =
    when (this) {
        LoginState.Idle -> false
        is LoginState.Running -> profile == id
        is LoginState.Ended -> profile == null || profile == id
        is LoginState.NoBrowser -> profile == null || profile == id
    }
