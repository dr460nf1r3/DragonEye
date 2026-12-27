package org.dr460nf1r3.dragoneye.push.notifications

import android.app.Notification
import kotlinx.coroutines.withTimeoutOrNull
import org.dr460nf1r3.dragoneye.core.model.StackError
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
        private val posted: PostedNotifications,
    ) {
        /** The second touch of a double touch arrives when the notification has the result and no such action. */
        suspend fun run(touch: ActionTouch) {
            val shown = posted.all[touch.tag]?.takeIf { intents.isOffered(touch, it) }
            when {
                shown == null -> Unit
                permission.isRefused(touch.action) -> posted.post(touch.tag, results.locked(shown, touch))
                else -> act(touch, shown)
            }
        }

        private suspend fun act(
            touch: ActionTouch,
            shown: Notification,
        ) {
            posted.post(touch.tag, results.running(shown, touch))
            val end = withTimeoutOrNull(LIMIT) { work.run(touch) } ?: ActionEnd.Failed(StackError.Unreachable)
            when (end) {
                is ActionEnd.Silenced -> posted.post(touch.tag, results.silenced(shown, touch, end.silence))
                ActionEnd.TakenBack -> posted.post(touch.tag, results.takenBack(shown))
                ActionEnd.Gone -> posted.cancel(touch.tag)
                ActionEnd.NeedsApp -> posted.post(touch.tag, results.needsApp(shown))
                is ActionEnd.Failed -> posted.post(touch.tag, results.failed(shown, touch, end.error))
            }
        }
    }
