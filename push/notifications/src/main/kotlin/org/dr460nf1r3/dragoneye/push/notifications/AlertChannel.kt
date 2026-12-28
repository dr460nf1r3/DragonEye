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
    ;

    fun idFor(profile: ProfileId): String = "${profile.value}/$id"
}
