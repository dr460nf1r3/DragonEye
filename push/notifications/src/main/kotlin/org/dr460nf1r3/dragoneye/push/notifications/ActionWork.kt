package org.dr460nf1r3.dragoneye.push.notifications

import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.notify.ActionResult
import org.dr460nf1r3.dragoneye.core.notify.NotificationActions
import org.dr460nf1r3.dragoneye.core.notify.RefreshQueue
import org.dr460nf1r3.dragoneye.core.notify.RefreshScope
import javax.inject.Inject

/**
 * Changes Alertmanager as the user touched it. Each change needs a refresh. Without one, the state of the phone still
 * has the silenced alerts, and they make no sound after the silence.
 */
internal class ActionWork
    @Inject
    constructor(
        private val profiles: ProfileStore,
        private val actions: NotificationActions,
        private val queue: RefreshQueue,
    ) {
        suspend fun run(touch: ActionTouch): ActionResult {
            val profile = profiles.profiles.first().find { it.id == touch.tag.profile }
            val result =
                when {
                    profile == null -> ActionResult.NothingToDo
                    touch.undo == null -> actions.run(profile, touch.action, touch.alerts)
                    else -> actions.undo(profile, touch.undo)
                }
            when (result) {
                is ActionResult.Done, ActionResult.NothingToDo, ActionResult.TakenBack -> refresh(touch)
                ActionResult.OpenApp, is ActionResult.Failed -> Unit
            }
            return result
        }

        /** Only the end of a silence makes alerts new. Also corrects the notification if nobody knows the result. */
        suspend fun refresh(touch: ActionTouch) {
            val new = if (touch.undo == null) emptySet() else touch.alerts
            queue.refresh(touch.tag.profile, RefreshScope.naming(new))
        }
    }
