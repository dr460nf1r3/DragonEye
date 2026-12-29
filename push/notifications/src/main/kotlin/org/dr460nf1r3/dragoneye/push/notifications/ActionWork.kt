package org.dr460nf1r3.dragoneye.push.notifications

import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.notify.ActionResult
import org.dr460nf1r3.dragoneye.core.notify.NotificationActions
import org.dr460nf1r3.dragoneye.core.notify.RefreshQueue
import org.dr460nf1r3.dragoneye.core.notify.isRefreshNeeded
import org.dr460nf1r3.dragoneye.core.notify.refreshAfterAction
import javax.inject.Inject

/** Changes Alertmanager as the user touched it, and refreshes the notifications after a change. */
internal class ActionWork
    @Inject
    constructor(
        private val profiles: ProfileStore,
        private val actions: NotificationActions,
        private val queue: RefreshQueue,
    ) {
        /** Null if the user deleted it. */
        suspend fun profileOf(touch: ActionTouch): Profile? =
            profiles.profiles.first().find { it.id == touch.tag.profile }

        suspend fun run(
            profile: Profile,
            touch: ActionTouch,
        ): ActionResult {
            val result = act(profile, touch)
            if (result.isRefreshNeeded) refresh(touch)
            return result
        }

        /** Also corrects the notification if nobody knows the result. */
        suspend fun refresh(touch: ActionTouch) {
            when (touch) {
                is AlertTouch -> queue.refreshAfterAction(touch.tag.profile, touch.alerts, touch.isUndo)
                is SilenceTouch -> queue.refreshSilences(touch.tag.profile)
            }
        }

        private suspend fun act(
            profile: Profile,
            touch: ActionTouch,
        ): ActionResult =
            when (touch) {
                is AlertTouch -> {
                    touch.undo?.let { actions.undo(profile, it) } ?: actions.run(profile, touch.action, touch.alerts)
                }

                is SilenceTouch -> {
                    touch.undo?.let { actions.restore(profile, touch.silence, it) }
                        ?: actions.change(profile, touch.silence, touch.action)
                }
            }
    }
