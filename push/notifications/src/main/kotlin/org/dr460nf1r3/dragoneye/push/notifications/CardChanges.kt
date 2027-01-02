package org.dr460nf1r3.dragoneye.push.notifications

import android.app.Notification
import android.content.Context
import androidx.core.app.NotificationCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import javax.inject.Inject

private const val UNDO_MILLISECONDS = 10_000L

/** Turns the notification that the user touched into the one of a result. None of them makes a sound. */
internal class CardChanges
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
        private val intents: ActionIntents,
        private val permission: ActionPermission,
        private val clock: Clock,
    ) {
        /** Without a sound, and with the time that is left until the end of a countdown. */
        fun originalOf(shown: Notification): NotificationCompat.Builder {
            val original = shown.original
            val card = NotificationCompat.Builder(context, original).setSilent(true)
            return original.countdownEnd?.let { card.countDownTo(it, now = clock.instant()) } ?: card
        }

        fun withText(
            shown: Notification,
            text: String,
        ): NotificationCompat.Builder {
            val content = shown.original.extras.getCharSequence(NotificationCompat.EXTRA_BIG_TEXT)
            val style = NotificationCompat.BigTextStyle().bigText(linesOf(text, content))
            return originalOf(shown)
                .setContentText(text)
                .setStyle(style)
                .keepOriginal(shown.original)
        }

        /** The app cannot open itself from the background, so the user must do it. */
        fun onlyOpen(
            shown: Notification,
            text: String,
        ): NotificationCompat.Builder =
            withText(shown, text)
                .clearActions()
                .addAction(0, context.getString(R.string.notifications_open), shown.contentIntent)

        /** Lets the user repeat the [touch], and choose another action if it is not an undo. */
        suspend fun repeatable(
            shown: Notification,
            touch: ActionTouch,
            text: String,
            isUnlockNeeded: Boolean = false,
        ): Notification {
            val card = withText(shown, text).clearActions()
            if (touch.isUndo) return card.addAction(buttonOf(touch)).build()
            shown.original.buttons.forEach { action ->
                val button = NotificationCompat.Action.Builder(action)
                if (isUnlockNeeded) button.setAuthenticationRequired(true)
                card.addAction(button.build())
            }
            return card.build()
        }

        suspend fun withUndoFor10Seconds(
            card: NotificationCompat.Builder,
            undo: ActionTouch,
        ): Notification =
            card
                .clearActions()
                .addAction(buttonOf(undo))
                .setTimeoutAfter(UNDO_MILLISECONDS)
                .markTemporary()
                .build()

        private suspend fun buttonOf(touch: ActionTouch) = intents.button(touch, permission.needsUnlock())
    }
