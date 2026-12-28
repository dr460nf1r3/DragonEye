package org.dr460nf1r3.dragoneye.push.notifications

import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.model.Profile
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
        /** Null if the user deleted it. */
        suspend fun profileOf(touch: ActionTouch): Profile? =
            profiles.profiles.first().find { it.id == touch.tag.profile }

        suspend fun run(
            profile: Profile,
            touch: ActionTouch,
        ): ActionResult {
            val result = act(profile, touch)
            when (result) {
                is ActionResult.Done,
                is ActionResult.Extended,
                is ActionResult.Ended,
                ActionResult.SilenceOver,
                ActionResult.NothingToDo,
                ActionResult.TakenBack,
                -> refresh(touch)

                ActionResult.OpenApp, is ActionResult.Failed -> Unit
            }
            return result
        }

        /** Also corrects the notification if nobody knows the result. */
        suspend fun refresh(touch: ActionTouch) {
            when (touch) {
                is AlertTouch -> queue.refresh(touch.tag.profile, RefreshScope.naming(touch.newAlerts))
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
