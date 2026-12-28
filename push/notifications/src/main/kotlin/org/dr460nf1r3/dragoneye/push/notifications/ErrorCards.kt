package org.dr460nf1r3.dragoneye.push.notifications

import android.app.Notification
import android.content.Context
import androidx.core.app.NotificationCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.notify.Delivery
import org.dr460nf1r3.dragoneye.core.ui.state.title
import javax.inject.Inject
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

/** Draws the notification that says that there is an alert, but not which one. */
internal class ErrorCards
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
        private val links: NotificationLinks,
    ) {
        fun cardOf(
            profile: Profile,
            error: StackError,
            delivery: Delivery,
        ): Notification =
            cardIn(profile, error)
                .setSubText(profile.name)
                .setContentIntent(links.open(profile.id, labels = null))
                .setAutoCancel(true)
                .setOnlyAlertOnce(true)
                .setSilent(delivery == Delivery.SILENT)
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setPublicVersion(cardIn(profile, error).build())
                .build()

        private fun cardIn(
            profile: Profile,
            error: StackError,
        ): NotificationCompat.Builder =
            NotificationCompat
                .Builder(context, AlertChannel.UNREADABLE.idFor(profile.id))
                .setSmallIcon(Icons.drawable.ui_eye)
                .setColor(AlertSeverity.CRITICAL.colorIn(context))
                .setContentTitle(context.getString(R.string.notifications_unreadable))
                .setContentText(context.getString(error.title))
    }
