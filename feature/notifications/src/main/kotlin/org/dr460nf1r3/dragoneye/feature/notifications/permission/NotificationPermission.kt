package org.dr460nf1r3.dragoneye.feature.notifications.permission

/** The permission `POST_NOTIFICATIONS` of this phone. */
internal enum class NotificationPermission {
    GRANTED,
    MISSING,

    /** Android does not show its dialog again, so only the system settings can change it. */
    REFUSED,
}
