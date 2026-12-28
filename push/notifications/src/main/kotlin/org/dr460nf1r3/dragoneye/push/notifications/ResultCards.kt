package org.dr460nf1r3.dragoneye.push.notifications

import android.app.Notification
import android.content.Context
import androidx.annotation.StringRes
import dagger.hilt.android.qualifiers.ApplicationContext
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.state.title
import javax.inject.Inject

/** Draws what an action did on the notification that the user touched. */
internal class ResultCards
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
        private val changes: CardChanges,
    ) {
        /** Keeps the actions, because Android can stop the app before the end. */
        suspend fun running(
            shown: Notification,
            touch: ActionTouch,
        ): Notification = changes.repeatable(shown, touch, context.getString(touch.text.running))

        suspend fun silenced(
            shown: Notification,
            touch: ActionTouch,
            undo: ActionTouch,
        ): Notification {
            val isAcknowledged = touch.text == ActionText.ACKNOWLEDGE
            val text = if (isAcknowledged) R.string.notifications_acknowledged else R.string.notifications_silenced
            return changes.withUndoFor10Seconds(changes.withText(shown, context.getString(text)), undo)
        }

        suspend fun failed(
            shown: Notification,
            touch: ActionTouch,
            error: StackError,
        ): Notification {
            val reason = context.getString(touch.text.failed, context.getString(error.title))
            return changes.repeatable(shown, touch, reason)
        }

        fun onlyOpen(
            shown: Notification,
            @StringRes text: Int,
        ): Notification = changes.onlyOpen(shown, context.getString(text)).build()

        suspend fun locked(
            shown: Notification,
            touch: ActionTouch,
        ): Notification =
            changes.repeatable(
                shown = shown,
                touch = touch,
                text = context.getString(R.string.notifications_unlock),
                isUnlockNeeded = true,
            )

        fun takenBack(shown: Notification): Notification = changes.originalOf(shown).build()
    }
