package org.dr460nf1r3.dragoneye.push.notifications

import android.app.NotificationManager
import androidx.annotation.StringRes
import org.dr460nf1r3.dragoneye.core.model.ProfileId

/** A notification channel. The user can change its sound in the system settings, so an [id] never changes. */
internal enum class AlertChannel(
    private val id: String,
    @get:StringRes val title: Int,
    val importance: Int,
) {
    CRITICAL("critical", R.string.notifications_channel_critical, NotificationManager.IMPORTANCE_HIGH),
    WARNING("warning", R.string.notifications_channel_warning, NotificationManager.IMPORTANCE_DEFAULT),
    INFO("info", R.string.notifications_channel_info, NotificationManager.IMPORTANCE_DEFAULT),
    OTHER("other", R.string.notifications_channel_other, NotificationManager.IMPORTANCE_DEFAULT),
    UNREADABLE("unreadable", R.string.notifications_channel_unreadable, NotificationManager.IMPORTANCE_HIGH),
    SILENCE("silence", R.string.notifications_channel_silence, NotificationManager.IMPORTANCE_DEFAULT),

    /**
     * Has only the summaries, and no alert. If three profiles have few notifications, Android 16 puts them into one
     * group and removes the summaries. It does not do this if a summary is silent and its notifications are not.
     */
    BUNDLE("bundle", R.string.notifications_channel_bundle, NotificationManager.IMPORTANCE_LOW),
    ;

    fun idFor(profile: ProfileId): String = "${profile.value}/$id"
}
