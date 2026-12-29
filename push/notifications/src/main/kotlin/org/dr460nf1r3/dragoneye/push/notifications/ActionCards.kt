package org.dr460nf1r3.dragoneye.push.notifications

import android.app.Notification
import org.dr460nf1r3.dragoneye.core.notify.ActionResult
import javax.inject.Inject

/** What the notification that the user touched shows during and after an action. */
internal class ActionCards
    @Inject
    constructor(
        private val results: ResultCards,
        private val silences: SilenceResultCards,
    ) {
        suspend fun locked(
            shown: Notification,
            touch: ActionTouch,
        ): Notification = results.locked(shown, touch)

        suspend fun running(
            shown: Notification,
            touch: ActionTouch,
        ): Notification = results.running(shown, touch)

        /** Null if nothing is left to show. */
        suspend fun after(
            shown: Notification,
            touch: ActionTouch,
            /** Null if nobody knows it. */
            result: ActionResult?,
        ): Notification? =
            when (result) {
                null -> results.onlyOpen(shown, R.string.notifications_unknown)
                is ActionResult.Done -> results.silenced(shown, touch, undo = touch.undoOf(result))
                is ActionResult.Extended -> silences.extended(shown, result.end, undo = touch.undoOf(result))
                is ActionResult.Ended -> silences.ended(shown, undo = touch.undoOf(result))
                ActionResult.SilenceOver -> silences.over(shown)
                ActionResult.TakenBack -> results.takenBack(shown)
                is ActionResult.NothingToDo -> null
                ActionResult.OpenApp -> results.onlyOpen(shown, R.string.notifications_confirm)
                is ActionResult.Failed -> results.failed(shown, touch, result.error)
            }
    }
