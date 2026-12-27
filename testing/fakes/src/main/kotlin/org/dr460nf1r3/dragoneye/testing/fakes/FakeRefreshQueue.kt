package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.notify.RefreshQueue
import org.dr460nf1r3.dragoneye.core.notify.RefreshScope

/** Records the work that the app does as soon as it has a network. */
class FakeRefreshQueue : RefreshQueue {
    val refreshes = mutableListOf<Pair<ProfileId, RefreshScope>>()

    override suspend fun refresh(
        profile: ProfileId,
        scope: RefreshScope,
    ) {
        refreshes += profile to scope
    }
}
