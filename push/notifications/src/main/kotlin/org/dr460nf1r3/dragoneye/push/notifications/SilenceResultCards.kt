package org.dr460nf1r3.dragoneye.push.notifications

import android.app.Notification
import android.content.Context
import android.text.format.DateFormat
import dagger.hilt.android.qualifiers.ApplicationContext
import org.dr460nf1r3.dragoneye.core.ui.time.TimeText
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

/** Draws the new end of a silence. The countdown to the old one would be wrong, so it goes. */
internal class SilenceResultCards
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
        private val changes: CardChanges,
        private val clock: Clock,
    ) {
        suspend fun extended(
            shown: Notification,
            end: Instant,
            undo: ActionTouch,
        ): Notification {
            val times =
                TimeText(context.resources, ZoneId.systemDefault(), is24Hour = DateFormat.is24HourFormat(context))
            val until = times.nearMoment(end, now = clock.instant())
            val card = changes.withText(shown, context.getString(R.string.notifications_silenced_until, until))
            card.setContentTitle(context.getString(R.string.notifications_extended)).withoutCountdown()
            return changes.withUndoFor10Seconds(card, undo)
        }

        suspend fun ended(
            shown: Notification,
            undo: ActionTouch,
        ): Notification {
            val card = changes.withText(shown, context.getString(R.string.notifications_ended_hint))
            card.setContentTitle(context.getString(R.string.notifications_ended)).withoutCountdown()
            return changes.withUndoFor10Seconds(card, undo)
        }

        /** Stays until the user removes it, because the silence that the user wanted to extend is gone. */
        fun over(shown: Notification): Notification =
            changes
                .onlyOpen(shown, context.getString(R.string.notifications_over))
                .setContentTitle(context.getString(R.string.notifications_ended))
                .withoutCountdown()
                .setTimeoutAfter(0)
                .setAutoCancel(true)
                .markTemporary()
                .build()
    }
