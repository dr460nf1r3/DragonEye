package org.dr460nf1r3.dragoneye.push.notifications

import android.app.Notification
import android.content.Context
import android.os.Bundle
import androidx.annotation.StringRes
import androidx.core.app.NotificationCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.state.title
import javax.inject.Inject

private const val ORIGINAL = "org.dr460nf1r3.dragoneye.original"
private const val UNDO_MILLISECONDS = 10_000L

/** True for the result of an action. Nobody needs to remove it, and a refresh must not take the undo away. */
internal val Notification.isTemporary: Boolean
    get() = timeoutAfter > 0

internal val Notification.original: Notification
    get() = extras.getParcelable(ORIGINAL, Notification::class.java) ?: this

internal val Notification.buttons: List<NotificationCompat.Action>
    get() = List(NotificationCompat.getActionCount(this)) { NotificationCompat.getAction(this, it) }.filterNotNull()

/**
 * Draws what an action did on the notification that the user touched. None of them makes a sound. Each one starts from
 * the notification before the first action, so that a second result does not contain the first one.
 */
internal class ResultCards
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
        private val intents: ActionIntents,
        private val permission: ActionPermission,
    ) {
        /** Keeps the actions, because Android can stop the app before the end. */
        suspend fun running(
            shown: Notification,
            touch: ActionTouch,
        ): Notification = shown.withText(context.getString(touch.text.running)).withActionsOf(shown, touch).build()

        suspend fun silenced(
            shown: Notification,
            touch: ActionTouch,
            silence: SilenceId,
        ): Notification {
            val isAcknowledged = touch.text == ActionText.ACKNOWLEDGE
            val text = if (isAcknowledged) R.string.notifications_acknowledged else R.string.notifications_silenced
            return shown
                .withText(context.getString(text))
                .withUndo(touch.copy(undo = silence))
                .setTimeoutAfter(UNDO_MILLISECONDS)
                .build()
        }

        suspend fun failed(
            shown: Notification,
            touch: ActionTouch,
            error: StackError,
        ): Notification {
            val reason = context.getString(touch.text.failed, context.getString(error.title))
            return shown.withText(reason).withActionsOf(shown, touch).build()
        }

        /** The app cannot open itself from the background, so the user must do it. */
        fun onlyOpen(
            shown: Notification,
            @StringRes text: Int,
        ): Notification =
            shown
                .withText(context.getString(text))
                .clearActions()
                .addAction(0, context.getString(R.string.notifications_open), shown.contentIntent)
                .build()

        suspend fun locked(
            shown: Notification,
            touch: ActionTouch,
        ): Notification =
            shown
                .withText(context.getString(R.string.notifications_unlock))
                .withActionsOf(shown, touch, needsUnlock = true)
                .build()

        fun takenBack(shown: Notification): Notification = shown.original.edit().build()

        private suspend fun NotificationCompat.Builder.withActionsOf(
            shown: Notification,
            touch: ActionTouch,
            needsUnlock: Boolean = false,
        ): NotificationCompat.Builder {
            if (touch.undo != null) return withUndo(touch)
            clearActions()
            shown.original.buttons.forEach { action ->
                val button = NotificationCompat.Action.Builder(action)
                if (needsUnlock) button.setAuthenticationRequired(true)
                addAction(button.build())
            }
            return this
        }

        private suspend fun NotificationCompat.Builder.withUndo(touch: ActionTouch): NotificationCompat.Builder =
            clearActions().addAction(intents.button(touch, permission.needsUnlock()))

        private fun Notification.withText(text: String): NotificationCompat.Builder {
            val content = original.extras.getCharSequence(NotificationCompat.EXTRA_BIG_TEXT)
            val style = NotificationCompat.BigTextStyle().bigText(listOfNotNull(text, content).joinToString("\n"))
            return original
                .edit()
                .setContentText(text)
                .setStyle(style)
                .addExtras(Bundle().apply { putParcelable(ORIGINAL, original) })
        }

        private fun Notification.edit() = NotificationCompat.Builder(context, this).setSilent(true)
    }
