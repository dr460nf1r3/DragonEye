package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.notify.PushMessage
import org.dr460nf1r3.dragoneye.core.notify.RefreshQueue

/** Records the work that the app does as soon as it has a network. */
class FakeRefreshQueue : RefreshQueue {
    val refreshes = mutableListOf<Pair<ProfileId, PushMessage?>>()

    override suspend fun refresh(
        profile: ProfileId,
        message: PushMessage?,
    ) {
        refreshes += profile to message
    }
}
