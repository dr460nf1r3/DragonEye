package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.notify.InvestigationQueue
import org.dr460nf1r3.dragoneye.core.notify.NotificationKey

/** Records the work in the order of the calls. */
class FakeInvestigationQueue : InvestigationQueue {
    val started = mutableListOf<Pair<ProfileId, NotificationKey>>()
    val cancelled = mutableListOf<Pair<ProfileId, NotificationKey>>()

    override suspend fun investigate(
        profile: ProfileId,
        group: NotificationKey,
    ) {
        started += profile to group
    }

    override suspend fun cancel(
        profile: ProfileId,
        group: NotificationKey,
    ) {
        cancelled += profile to group
    }
}
