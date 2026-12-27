package org.dr460nf1r3.dragoneye.push.notifications

import android.app.Notification
import android.content.Context
import androidx.core.app.NotificationCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.notify.AlertNotification
import org.dr460nf1r3.dragoneye.core.notify.Delivery
import org.dr460nf1r3.dragoneye.core.notify.NotificationAction
import javax.inject.Inject

/** Draws the notification of an alert group. */
internal class AlertCards
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
        private val links: NotificationLinks,
        private val intents: ActionIntents,
        private val permission: ActionPermission,
    ) {
        suspend fun cardOf(
            profile: Profile,
            content: AlertNotification,
        ): Notification {
            val worst = content.alerts.first()
            val text = context.linesOf(content.alerts)
            val link = links.open(profile.id, content.labels)
            val card =
                cardIn(profile, content)
                    .setContentTitle(context.titleOf(worst))
                    .setContentText(text.lineSequence().first())
                    .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                    .setSubText(profile.name)
                    .setContentIntent(link)
                    .setAutoCancel(true)
                    .setWhen(worst.startedAt.toEpochMilli())
                    .setShowWhen(true)
                    .setSilent(content.delivery == Delivery.SILENT)
                    .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                    .setPublicVersion(publicCardOf(profile, content))
            listOf(NotificationAction.ACKNOWLEDGE, NotificationAction.SILENCE_ONE_HOUR).forEach { action ->
                val alerts = content.alerts.mapTo(mutableSetOf(), Alert::fingerprint)
                val touch = ActionTouch(NotificationTag.forGroup(profile.id, content.key), action, alerts)
                card.addAction(intents.button(touch, permission.needsUnlock(action)))
            }
            return card.addAction(0, context.getString(R.string.notifications_open), link).build()
        }

        private fun publicCardOf(
            profile: Profile,
            content: AlertNotification,
        ): Notification =
            cardIn(profile, content)
                .setContentTitle(context.getString(R.string.notifications_public))
                .setContentText(context.countsOf(content.alerts))
                .build()

        private fun cardIn(
            profile: Profile,
            content: AlertNotification,
        ): NotificationCompat.Builder {
            val style = content.severity.style
            return NotificationCompat
                .Builder(context, style.channel.idFor(profile.id))
                .setSmallIcon(R.drawable.notifications_eye)
                .setColor(content.severity.colorIn(context))
        }
    }
