package org.dr460nf1r3.dragoneye.push.notifications

import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.notify.Delivery
import org.dr460nf1r3.dragoneye.core.notify.InvestigationState
import org.dr460nf1r3.dragoneye.core.notify.NotificationDisplay
import org.dr460nf1r3.dragoneye.core.notify.NotificationKey
import org.dr460nf1r3.dragoneye.core.notify.NotificationPlan
import org.dr460nf1r3.dragoneye.core.notify.SilencePlan
import javax.inject.Inject

internal class AndroidNotificationDisplay
    @Inject
    constructor(
        private val cards: AlertCards,
        private val investigations: InvestigationCards,
        private val silences: SilenceCards,
        private val errors: ErrorCards,
        private val channels: NotificationChannels,
        private val posted: PostedNotifications,
    ) : NotificationDisplay {
        override fun canShow(): Boolean = posted.canPost()

        override suspend fun show(
            profile: Profile,
            plan: NotificationPlan,
        ) {
            posted.cancel(NotificationTag.forError(profile.id))
            val shown = posted.all
            plan.cancel
                .map { NotificationTag.forGroup(profile.id, it) }
                .filterNot { shown[it]?.isTemporary == true }
                .forEach(posted::cancel)
            channels.add(profile)
            plan.show.forEach { content ->
                val tag = NotificationTag.forGroup(profile.id, content.key)
                if (!content.isUpdateOnly || tag in shown) posted.post(tag, cards.cardOf(profile, content))
            }
        }

        override suspend fun showInvestigation(
            profile: Profile,
            group: NotificationKey,
            state: InvestigationState?,
        ) {
            posted.update(NotificationTag.forGroup(profile.id, group)) { investigations.redraw(it, state) }
        }

        override suspend fun showSilences(
            profile: Profile,
            plan: SilencePlan,
        ) {
            val shown = posted.all
            plan.cancel
                .map { NotificationTag.forSilence(profile.id, it) }
                .filterNot { shown[it]?.isTemporary == true }
                .forEach(posted::cancel)
            if (plan.show.isNotEmpty()) channels.add(profile)
            plan.show.forEach { content ->
                val tag = NotificationTag.forSilence(profile.id, content.silence.id)
                if (!content.isUpdateOnly || tag in shown) posted.post(tag, silences.cardOf(profile, content))
            }
        }

        override suspend fun showUnreadable(
            profile: Profile,
            error: StackError,
            delivery: Delivery,
        ) {
            channels.add(profile)
            posted.post(NotificationTag.forError(profile.id), errors.cardOf(profile, error, delivery))
        }

        override fun removeAll(profile: ProfileId) {
            posted.all.keys
                .filter { it.profile == profile }
                .forEach(posted::cancel)
        }

        override fun removeAlerts(profile: ProfileId) {
            posted.all.keys
                .filter { it.profile == profile && it != NotificationTag.forError(profile) }
                .forEach(posted::cancel)
        }
    }
