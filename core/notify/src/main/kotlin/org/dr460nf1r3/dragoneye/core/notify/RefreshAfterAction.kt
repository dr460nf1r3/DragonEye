package org.dr460nf1r3.dragoneye.core.notify

import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.model.ProfileId

/**
 * Whether the notifications need a refresh after this result. Without one, the state of the phone still has the
 * silenced alerts, and they make no sound after the silence.
 */
public val ActionResult.isRefreshNeeded: Boolean
    get() =
        when (this) {
            is ActionResult.Done,
            is ActionResult.SilenceChanged,
            ActionResult.SilenceOver,
            is ActionResult.NothingToDo,
            ActionResult.TakenBack,
            -> true

            ActionResult.OpenApp, is ActionResult.Failed -> false
        }

/** Also corrects the notifications if nobody knows the result. Only the end of a silence makes the [alerts] new. */
public suspend fun RefreshQueue.refreshAfterAction(
    profile: ProfileId,
    alerts: Set<Fingerprint>,
    isUndo: Boolean,
) {
    refresh(profile, RefreshScope.naming(if (isUndo) alerts else emptySet()))
}
