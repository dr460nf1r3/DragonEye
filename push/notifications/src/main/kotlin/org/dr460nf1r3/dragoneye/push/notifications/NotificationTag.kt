package org.dr460nf1r3.dragoneye.push.notifications

import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.notify.NotificationKey

/** Names a notification in Android. It has the profile, because two profiles can have the same alert group. */
@JvmInline
internal value class NotificationTag(
    val value: String,
) {
    val profile: ProfileId
        get() = ProfileId(value.substringBeforeLast(SEPARATOR))
    val isSummary: Boolean
        get() = this == forSummary(profile)

    companion object {
        private const val SEPARATOR = '/'

        fun forGroup(
            profile: ProfileId,
            key: NotificationKey,
        ) = NotificationTag("${profile.value}$SEPARATOR${key.value}")

        fun forSilence(
            profile: ProfileId,
            silence: SilenceId,
        ) = NotificationTag("${profile.value}${SEPARATOR}silence-${silence.value}")

        fun forError(profile: ProfileId) = NotificationTag("${profile.value}${SEPARATOR}unreadable")

        fun forSummary(profile: ProfileId) = NotificationTag("${profile.value}${SEPARATOR}summary")
    }
}
