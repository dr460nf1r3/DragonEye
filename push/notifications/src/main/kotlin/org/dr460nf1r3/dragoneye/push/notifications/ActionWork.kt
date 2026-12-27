package org.dr460nf1r3.dragoneye.push.notifications

import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.notify.ActionResult
import org.dr460nf1r3.dragoneye.core.notify.DeviceId
import org.dr460nf1r3.dragoneye.core.notify.NotificationActions
import org.dr460nf1r3.dragoneye.core.notify.PushMessage
import org.dr460nf1r3.dragoneye.core.notify.RefreshQueue
import javax.inject.Inject

/**
 * Changes Alertmanager as the user touched it.
 *
 * Each change needs a refresh. Without one, the state of the phone still has the silenced alerts, and they make no
 * sound after the silence. The refresh names the alerts that can be new, because without a message each alert of the
 * profile can be.
 */
internal class ActionWork
    @Inject
    constructor(
        private val profiles: ProfileStore,
        private val actions: NotificationActions,
        private val queue: RefreshQueue,
    ) {
        suspend fun run(touch: ActionTouch): ActionEnd {
            val profile = profiles.profiles.first().find { it.id == touch.tag.profile }
            return when {
                profile == null -> ActionEnd.Gone
                touch.undo == null -> change(profile, touch)
                else -> takeBack(profile, touch.undo, touch.alerts)
            }
        }

        private suspend fun change(
            profile: Profile,
            touch: ActionTouch,
        ): ActionEnd =
            when (val result = actions.run(profile, touch.action, touch.alerts)) {
                is ActionResult.Done -> ActionEnd.Silenced(result.silence).also { refresh(profile) }
                ActionResult.NothingToDo -> ActionEnd.Gone.also { refresh(profile) }
                ActionResult.OpenApp -> ActionEnd.NeedsApp
                is ActionResult.Failed -> ActionEnd.Failed(result.error)
            }

        private suspend fun takeBack(
            profile: Profile,
            silence: SilenceId,
            alerts: Set<Fingerprint>,
        ): ActionEnd =
            when (val end = actions.undo(profile, silence)) {
                is Outcome.Success -> ActionEnd.TakenBack.also { refresh(profile, new = alerts) }
                is Outcome.Failure -> ActionEnd.Failed(end.error)
            }

        private suspend fun refresh(
            profile: Profile,
            new: Set<Fingerprint> = emptySet(),
        ) {
            queue.refresh(profile.id, PushMessage.naming(DeviceId.random(), new.toList(), resolved = emptyList()))
        }
    }
