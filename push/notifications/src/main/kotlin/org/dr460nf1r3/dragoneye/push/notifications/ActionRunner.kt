package org.dr460nf1r3.dragoneye.push.notifications

import android.app.Notification
import kotlinx.coroutines.withTimeoutOrNull
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.notify.ActionResult
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

private val LIMIT = 8.seconds

/**
 * Does what the user touched, and shows the end on the same notification. Android stops a receiver after 10 seconds, so
 * the limit leaves time for the start of the app and for the notification.
 */
internal class ActionRunner
    @Inject
    constructor(
        private val work: ActionWork,
        private val intents: ActionIntents,
        private val permission: ActionPermission,
        private val results: ResultCards,
        private val silences: SilenceResultCards,
        private val posted: PostedNotifications,
    ) {
        /** The second touch of a double touch arrives when the notification has the result and no such action. */
        suspend fun run(touch: ActionTouch) {
            val shown = posted.all[touch.tag]?.takeIf { intents.isOffered(touch, it) }
            when {
                shown == null -> Unit
                permission.isRefused() -> posted.post(touch.tag, results.locked(shown, touch))
                else -> act(touch, shown)
            }
        }

        private suspend fun act(
            touch: ActionTouch,
            shown: Notification,
        ) {
            posted.post(touch.tag, results.running(shown, touch))
            when (val result = withTimeoutOrNull(LIMIT) { work.run(touch) }) {
                null, ActionResult.Failed(StackError.AnswerLost) -> {
                    posted.post(touch.tag, results.onlyOpen(shown, R.string.notifications_unknown))
                    work.refresh(touch)
                }

                is ActionResult.Done -> {
                    posted.post(touch.tag, results.silenced(shown, touch, undo = touch.undoOf(result)))
                }

                is ActionResult.Extended -> {
                    posted.post(touch.tag, silences.extended(shown, result.end, undo = touch.undoOf(result)))
                }

                is ActionResult.Ended -> {
                    posted.post(touch.tag, silences.ended(shown, undo = touch.undoOf(result)))
                }

                ActionResult.SilenceOver -> {
                    posted.post(touch.tag, silences.over(shown))
                }

                ActionResult.TakenBack -> {
                    posted.post(touch.tag, results.takenBack(shown))
                }

                is ActionResult.NothingToDo -> {
                    posted.cancel(touch.tag)
                }

                ActionResult.OpenApp -> {
                    posted.post(touch.tag, results.onlyOpen(shown, R.string.notifications_confirm))
                }

                is ActionResult.Failed -> {
                    posted.post(touch.tag, results.failed(shown, touch, result.error))
                }
            }
        }
    }
