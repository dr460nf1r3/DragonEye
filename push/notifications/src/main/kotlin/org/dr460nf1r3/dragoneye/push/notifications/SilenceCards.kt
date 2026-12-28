package org.dr460nf1r3.dragoneye.push.notifications

import android.app.Notification
import android.content.Context
import androidx.core.app.NotificationCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.notify.Delivery
import org.dr460nf1r3.dragoneye.core.notify.SilenceAction
import org.dr460nf1r3.dragoneye.core.notify.SilenceNotification
import java.time.Clock
import javax.inject.Inject
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

/** Counts down to the end of a silence and offers to change it. */
internal class SilenceCards
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
        private val links: NotificationLinks,
        private val intents: ActionIntents,
        private val permission: ActionPermission,
        private val posted: PostedNotifications,
        private val clock: Clock,
    ) {
        /**
         * A silence of the user is a Live Update, because the user started it. Without the permission for one it is a
         * usual notification, which is not ongoing, so that a swipe removes it.
         */
        suspend fun cardOf(
            profile: Profile,
            content: SilenceNotification,
        ): Notification {
            val silence = content.silence
            val matchers = silence.matchers.joinToString()
            val isLive = content.isOwn && posted.canPromote()
            val card =
                lockScreenCardOf(profile, silence)
                    .setContentText(matchers)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(linesOf(content, matchers)))
                    .setSubText(profile.name)
                    .setContentIntent(links.openSilences(profile.id))
                    .setOngoing(isLive)
                    .setRequestPromotedOngoing(isLive)
                    .setAutoCancel(!isLive)
                    .setOnlyAlertOnce(true)
                    .setSilent(content.delivery == Delivery.SILENT)
                    .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                    .setPublicVersion(lockScreenCardOf(profile, silence).build())
            val tag = NotificationTag.forSilence(profile.id, silence.id)
            val isUnlockNeeded = permission.needsUnlock()
            SilenceAction.entries.forEach { action ->
                card.addAction(intents.button(SilenceTouch(tag, silence.id, action), isUnlockNeeded))
            }
            return card.build()
        }

        private fun linesOf(
            content: SilenceNotification,
            matchers: String,
        ): String {
            val creator = context.getString(R.string.notifications_silence_by, content.silence.creator)
            return listOfNotNull(matchers, content.silence.comment, creator.takeUnless { content.isOwn })
                .joinToString("\n")
        }

        private fun lockScreenCardOf(
            profile: Profile,
            silence: Silence,
        ): NotificationCompat.Builder {
            val title =
                if (silence.isAcknowledgement) {
                    R.string.notifications_acknowledgement_ends
                } else {
                    R.string.notifications_silence_ends
                }
            return NotificationCompat
                .Builder(context, AlertChannel.SILENCE.idFor(profile.id))
                .setSmallIcon(Icons.drawable.ui_eye)
                .setContentTitle(context.getString(title))
                .countDownTo(silence.end, now = clock.instant())
        }
    }
