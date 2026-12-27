package org.dr460nf1r3.dragoneye.push

import android.app.PendingIntent
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.push.notifications.NotificationLinks
import javax.inject.Inject

internal class ActivityLinks
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) : NotificationLinks {
        override fun open(
            profile: ProfileId,
            labels: Map<String, String>?,
        ): PendingIntent {
            val intent = NotificationTarget(profile, labels).toIntent(context)
            return PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
        }
    }
