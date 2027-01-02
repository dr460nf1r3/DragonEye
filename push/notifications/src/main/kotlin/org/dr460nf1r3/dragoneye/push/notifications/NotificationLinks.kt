package org.dr460nf1r3.dragoneye.push.notifications

import android.app.PendingIntent
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.notify.NotificationKey

/** What the app gives to this module. A touch on a notification opens the app behind its lock. */
interface NotificationLinks {
    /** Opens the alerts of the group with these [labels]. They are null after an error, and it opens the profile. */
    fun open(
        profile: ProfileId,
        labels: Map<String, String>?,
    ): PendingIntent

    /** Opens the verdict of the assistant for the [group], or the run that will give one. */
    fun openInvestigation(
        profile: ProfileId,
        group: NotificationKey,
    ): PendingIntent

    fun openSilences(profile: ProfileId): PendingIntent
}
