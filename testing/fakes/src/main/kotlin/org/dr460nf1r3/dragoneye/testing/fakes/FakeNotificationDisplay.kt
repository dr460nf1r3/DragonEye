package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.notify.Delivery
import org.dr460nf1r3.dragoneye.core.notify.InvestigationState
import org.dr460nf1r3.dragoneye.core.notify.NotificationDisplay
import org.dr460nf1r3.dragoneye.core.notify.NotificationKey
import org.dr460nf1r3.dragoneye.core.notify.NotificationPlan
import org.dr460nf1r3.dragoneye.core.notify.SilencePlan

/** Records what the user would see. */
class FakeNotificationDisplay(
    /** False if the user did not permit notifications. */
    var isPermitted: Boolean = true,
) : NotificationDisplay {
    val plans = mutableListOf<NotificationPlan>()
    val silencePlans = mutableListOf<SilencePlan>()

    /** What the user would read in the notification of each group, in the order of the changes. */
    val investigations = mutableListOf<Pair<NotificationKey, InvestigationState?>>()

    /** The profiles that lost their notifications. */
    val removed = mutableListOf<ProfileId>()

    /** Not null while the notification is there that says that the app cannot read the alerts. */
    var unreadable: Pair<StackError, Delivery>? = null

    override fun canShow(): Boolean = isPermitted

    override suspend fun show(
        profile: Profile,
        plan: NotificationPlan,
    ) {
        plans += plan
        unreadable = null
    }

    override suspend fun showInvestigation(
        profile: Profile,
        group: NotificationKey,
        state: InvestigationState?,
    ) {
        investigations += group to state
    }

    override suspend fun showSilences(
        profile: Profile,
        plan: SilencePlan,
    ) {
        silencePlans += plan
    }

    override suspend fun showUnreadable(
        profile: Profile,
        error: StackError,
        delivery: Delivery,
    ) {
        unreadable = error to delivery
    }

    override fun removeAll(profile: ProfileId) {
        removeAlerts(profile)
        unreadable = null
    }

    override fun removeAlerts(profile: ProfileId) {
        plans.clear()
        silencePlans.clear()
    }
}
