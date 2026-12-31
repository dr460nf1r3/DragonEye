package org.dr460nf1r3.dragoneye.feature.alerts.feed

import org.dr460nf1r3.dragoneye.core.model.ProfileId

/** What a screen shows, so an action is for the alerts that the user saw and for the profile that they have. */
internal interface ShownAlerts {
    /** Null if the screen shows no alerts of the [profile]. */
    fun alertsOf(profile: ProfileId): AlertFeed.State.Loaded?

    /** False when another user can have the [profile] by now. */
    suspend fun hasOwner(profile: ProfileId): Boolean
}
