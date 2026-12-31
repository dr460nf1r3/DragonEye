package org.dr460nf1r3.dragoneye.feature.settings.profile

import org.dr460nf1r3.dragoneye.core.model.Profile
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

    data object ReplaceKey : ProfileAction

    /** A choice that the app keeps at once. */
    sealed interface Change : ProfileAction {
        fun applyTo(profile: Profile): Profile
    }

    data class ChoosePrometheus(
        val uid: String,
    ) : Change {
        override fun applyTo(profile: Profile): Profile = profile.copy(prometheusUid = uid)
    }

    /** Null leaves the profile without alerts. */
    data class ChooseAlertmanager(
        val uid: String?,
    ) : Change {
        override fun applyTo(profile: Profile): Profile = profile.copy(alertmanagerUid = uid)
    }

    /** Null leaves the profile without logs, and the app then proposes none. */
    data class ChooseLoki(
        val uid: String?,
    ) : Change {
        override fun applyTo(profile: Profile): Profile = profile.copy(lokiUid = uid, isLokiDeclined = uid == null)
    }

    /** The news panels must not ask the [host] any more. */
    data class ForbidFeed(
        val host: String,
    ) : Change {
        override fun applyTo(profile: Profile): Profile = profile.copy(feedHosts = profile.feedHosts - host)
    }
}
