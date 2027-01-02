package org.dr460nf1r3.dragoneye.push.notifications

import android.app.Notification
import kotlinx.coroutines.withTimeoutOrNull
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.notify.ActionResult
import org.dr460nf1r3.dragoneye.core.notify.ShownNotifications
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

private val LIMIT = 8.seconds

private val LOST = ActionResult.Failed(StackError.AnswerLost)

/**
 * Does what the user touched, and shows the end on the same notification. Android stops a receiver after 10 seconds, so
 * the limit leaves time for the start of the app and for the notification. After a sign-out it shows nothing.
 */
internal class ActionRunner
    @Inject
    constructor(
        private val work: ActionWork,
        private val intents: ActionIntents,
        private val permission: ActionPermission,
        private val cards: ActionCards,
        private val posted: PostedNotifications,
        private val notifications: ShownNotifications,
    ) {
        /** The second touch of a double touch arrives when the notification has the result and no such action. */
        suspend fun run(touch: ActionTouch) {
            val shown = posted.all[touch.tag]?.takeIf { intents.isOffered(touch, it) } ?: return
            val profile = work.profileOf(touch)
            when {
                profile == null -> posted.cancel(touch.tag)
                permission.isRefused() -> posted.post(touch.tag, cards.locked(alertBelow(touch, shown), touch))
                else -> act(profile, touch, shown)
            }
        }

        private suspend fun act(
            profile: Profile,
            touch: ActionTouch,
            shown: Notification,
        ) {
            notifications.change(profile) {
                posted.post(touch.tag, cards.running(alertBelow(touch, shown), touch))
            }
            val result = withTimeoutOrNull(LIMIT) { work.run(profile, touch) }.takeUnless { it == LOST }
            notifications.change(profile) { show(touch, shown, result) }
            if (result == null) work.refresh(touch)
        }

        private suspend fun show(
            touch: ActionTouch,
            shown: Notification,
            result: ActionResult?,
        ) {
            val card = cards.after(alertBelow(touch, shown), touch, result)
            if (card == null) posted.cancel(touch.tag) else posted.post(touch.tag, card)
        }

        private fun alertBelow(
            touch: ActionTouch,
            shown: Notification,
        ): Notification = (posted.latest(touch.tag) ?: shown).original
    }
