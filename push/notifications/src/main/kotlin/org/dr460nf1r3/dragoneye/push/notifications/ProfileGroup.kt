package org.dr460nf1r3.dragoneye.push.notifications

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import javax.inject.Inject
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

/**
 * Lets Android show the notifications of a profile as one. Without a summary of the app, Android puts the ones of all
 * profiles into one group, and a touch on it opens the app in the profile that is active.
 */
internal class ProfileGroup
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
        private val links: NotificationLinks,
    ) {
        /** The start of each notification that is not a summary. */
        fun cardIn(
            profile: ProfileId,
            channel: AlertChannel,
        ): NotificationCompat.Builder = builderIn(profile, channel).setDeleteIntent(goneIntentOf(profile))

        /** A touch that removes a summary also removes its [cards], so it stays if one of them must stay. */
        fun summaryOf(
            profile: ProfileId,
            cards: Collection<Notification>,
        ): Notification =
            summaryIn(profile)
                .setGroupSummary(true)
                .setSilent(true)
                .setSubText(cards.firstNotNullOfOrNull { it.subText })
                .setContentIntent(links.open(profile, labels = emptyMap()))
                .setAutoCancel(cards.all { it.isAutoCancel })
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setPublicVersion(summaryIn(profile).build())
                .build()

        private fun summaryIn(profile: ProfileId): NotificationCompat.Builder =
            builderIn(profile, AlertChannel.BUNDLE)
                .setContentTitle(context.getString(R.string.notifications_bundle))

        private fun builderIn(
            profile: ProfileId,
            channel: AlertChannel,
        ): NotificationCompat.Builder =
            NotificationCompat
                .Builder(context, channel.idFor(profile))
                .setSmallIcon(Icons.drawable.ui_eye)
                .setGroup(profile.value)

        private fun goneIntentOf(profile: ProfileId): PendingIntent {
            val intent =
                Intent(context, NotificationGoneReceiver::class.java)
                    .setData(Uri.fromParts("profile", profile.value, null))
            return PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
        }

        companion object {
            /** Null if the intent does not come from a notification of [cardIn]. */
            fun profileOf(gone: Intent): ProfileId? = gone.data?.schemeSpecificPart?.let(::ProfileId)

            /** False if the [shown] summary needs an update to be as the [wanted] one. */
            fun isSame(
                shown: Notification,
                wanted: Notification,
            ): Boolean = shown.subText == wanted.subText && shown.isAutoCancel == wanted.isAutoCancel
        }
    }
