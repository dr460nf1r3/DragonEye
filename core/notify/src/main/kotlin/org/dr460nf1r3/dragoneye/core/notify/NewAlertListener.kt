package org.dr460nf1r3.dragoneye.core.notify

import org.dr460nf1r3.dragoneye.core.model.Profile

/** Hears of new alerts after the user can see them, so nothing that it does can delay or prevent a notification. */
public fun interface NewAlertListener {
    /** Each of the [notifications] has at least one [fresh][AlertNotification.fresh] alert. */
    public suspend fun onShown(
        profile: Profile,
        notifications: List<AlertNotification>,
    )

    /** The investigations of the [groups] are not in the store any more, so nobody needs the work for them. */
    public suspend fun onGone(
        profile: Profile,
        groups: Set<NotificationKey>,
    ): Unit = Unit
}
