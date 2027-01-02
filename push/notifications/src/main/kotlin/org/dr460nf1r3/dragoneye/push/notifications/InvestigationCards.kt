package org.dr460nf1r3.dragoneye.push.notifications

import android.app.Notification
import android.content.Context
import androidx.core.app.NotificationCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import org.dr460nf1r3.dragoneye.core.notify.InvestigationState
import javax.inject.Inject

/** Draws what the assistant knows into the notification of an alert group. */
internal class InvestigationCards
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) {
        /** Finishes a [card] that has the actions which change something. The [public] one is for the lock screen. */
        fun draw(
            card: NotificationCompat.Builder,
            public: NotificationCompat.Builder,
            alert: AlertCard,
            state: InvestigationState?,
        ): Notification {
            val text = context.linesOf(alert.text, state)
            val isOpened = state is InvestigationState.Running || state is InvestigationState.Judged
            val link = if (isOpened) alert.investigationLink else alert.alertsLink
            return card
                .setContentText(text.firstLine())
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(link)
                .setPublicVersion(public.setContentText(context.publicTextOf(alert.counts, state)).build())
                .addAction(0, context.getString(R.string.notifications_open), link)
                .build()
        }

        /**
         * Changes the alert without a sound. If the [shown] notification is the result of an action, it keeps what the
         * user reads, and only the alert below it changes. Null if there is nothing to change.
         */
        fun redraw(
            shown: Notification,
            state: InvestigationState?,
        ): Notification? {
            val original = shown.original
            val alert = original.alertCard ?: return null
            val public = NotificationCompat.Builder(context, checkNotNull(original.publicVersion))
            val card = silent(original).clearActions()
            original.buttons.dropLast(1).forEach(card::addAction)
            val changed = draw(card = card, public = public, alert = alert, state = state)
            return if (original === shown) changed else silent(shown).keepOriginal(changed).build()
        }

        private fun silent(shown: Notification): NotificationCompat.Builder =
            NotificationCompat.Builder(context, shown).setSilent(true).setOnlyAlertOnce(true)

        private fun CharSequence.firstLine(): CharSequence = subSequence(lineSequence().first().indices)
    }
