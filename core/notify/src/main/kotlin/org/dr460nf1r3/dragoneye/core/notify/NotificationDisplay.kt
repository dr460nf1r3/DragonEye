package org.dr460nf1r3.dragoneye.core.notify

import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError

/** The notifications of Android. */
public interface NotificationDisplay {
    /** False without the permission of the user. */
    public fun canShow(): Boolean

    /** Makes the changes of the [plan], and removes the notification of [showUnreadable]. */
    public suspend fun show(
        profile: Profile,
        plan: NotificationPlan,
    )

    /**
     * Changes the text of the notification of the [group] without a sound. Does nothing if it is not there any more,
     * because the user can have removed it. Null removes what an earlier call added.
     */
    public suspend fun showInvestigation(
        profile: Profile,
        group: NotificationKey,
        state: InvestigationState?,
    )

    /** Makes the changes of the [plan]. The notification of a silence goes by itself at the end of the silence. */
    public suspend fun showSilences(
        profile: Profile,
        plan: SilencePlan,
    )

    /**
     * Says that there is a new alert that the app cannot read. A second call for the same profile makes no sound while
     * the notification is still there.
     */
    public suspend fun showUnreadable(
        profile: Profile,
        error: StackError,
        delivery: Delivery,
    )

    /** Removes each notification of the [profile], also the result of an action and a Live Update. */
    public fun removeAll(profile: ProfileId)

    /** Does the same, but keeps the notification of [showUnreadable], which names no alert. */
    public fun removeAlerts(profile: ProfileId)
}
