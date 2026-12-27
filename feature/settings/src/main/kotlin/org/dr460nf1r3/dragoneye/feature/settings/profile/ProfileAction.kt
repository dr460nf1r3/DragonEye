package org.dr460nf1r3.dragoneye.feature.settings.profile

import org.dr460nf1r3.dragoneye.feature.settings.login.Credentials

/** What the user can do on the screen of a profile. */
internal sealed interface ProfileAction {
    data object SignIn : ProfileAction

    data class Submit(
        val credentials: Credentials,
    ) : ProfileAction

    data object SignOut : ProfileAction

    data object Activate : ProfileAction

    data object Edit : ProfileAction

    data object Delete : ProfileAction

    data object ReloadSources : ProfileAction

    data class ChoosePrometheus(
        val uid: String,
    ) : ProfileAction

    /** Null hides the alerts of the profile. */
    data class ChooseAlertmanager(
        val uid: String?,
    ) : ProfileAction

    /** Null hides the logs of the profile. */
    data class ChooseLoki(
        val uid: String?,
    ) : ProfileAction
}
