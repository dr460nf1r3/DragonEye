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
        private val investigations: InvestigationCards,
        private val group: ProfileGroup,
        private val links: NotificationLinks,
        private val intents: ActionIntents,
        private val permission: ActionPermission,
    ) {
        suspend fun cardOf(
            profile: Profile,
            content: AlertNotification,
        ): Notification {
            val worst = content.alerts.first()
            val alert =
                AlertCard(
                    text = context.linesOf(content.alerts),
                    counts = context.countsOf(content.alerts),
                    alertsLink = links.open(profile.id, content.labels),
                    investigationLink = links.openInvestigation(profile.id, content.key),
                )
            val card =
                cardIn(profile, content)
                    .setContentTitle(context.titleOf(worst))
                    .setSubText(profile.name)
                    .setAutoCancel(true)
                    .setWhen(worst.startedAt.toEpochMilli())
                    .setShowWhen(true)
                    .setSilent(content.delivery == Delivery.SILENT)
                    .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                    .keepAlert(alert)
            NotificationAction.entries.forEach { action ->
                val alerts = content.alerts.mapTo(mutableSetOf(), Alert::fingerprint)
                val touch = AlertTouch(NotificationTag.forGroup(profile.id, content.key), action, alerts)
                card.addAction(intents.button(touch, permission.needsUnlock()))
            }
            return investigations.draw(
                card = card,
                public = publicCardOf(profile, content),
                alert = alert,
                state = content.investigation,
            )
        }

        private fun publicCardOf(
            profile: Profile,
            content: AlertNotification,
        ): NotificationCompat.Builder =
            cardIn(profile, content).setContentTitle(context.getString(R.string.notifications_public))

        private fun cardIn(
            profile: Profile,
            content: AlertNotification,
        ): NotificationCompat.Builder =
            group
                .cardIn(profile.id, content.severity.style.channel)
                .setColor(content.severity.colorIn(context))
    }
