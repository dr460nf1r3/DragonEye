package org.dr460nf1r3.dragoneye.push.notifications

import android.Manifest
import android.app.Notification
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.app.NotificationManagerCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

private const val ID = 1

/** The notifications of this module that Android shows now. */
internal class PostedNotifications
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) {
        private val manager = NotificationManagerCompat.from(context)

        val all: Map<NotificationTag, Notification>
            get() =
                manager.activeNotifications
                    .filter { it.id == ID && it.tag != null }
                    .associate { NotificationTag(it.tag) to it.notification }

        fun canPost(): Boolean = manager.areNotificationsEnabled()

        /** False if the user turned the Live Updates of the app off, or if the phone has none. */
        fun canPromote(): Boolean = manager.canPostPromotedNotifications()

        /** Without the permission this has no effect, because the user can take it away at any time. */
        fun post(
            tag: NotificationTag,
            notification: Notification,
        ) {
            val permission = context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
            if (permission == PackageManager.PERMISSION_GRANTED) manager.notify(tag.value, ID, notification)
        }

        fun cancel(tag: NotificationTag) {
            manager.cancel(tag.value, ID)
        }
    }
