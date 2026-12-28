package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.notify.RefreshQueue
import org.dr460nf1r3.dragoneye.core.notify.RefreshScope
import java.time.Instant

/** Records the work that the app does as soon as it has a network. */
class FakeRefreshQueue : RefreshQueue {
    val refreshes = mutableListOf<Pair<ProfileId, RefreshScope>>()

    /** The profiles whose silences are refreshed at once. */
    val silences = mutableListOf<ProfileId>()

    /** When the silences of each profile are refreshed. */
    val wakeUps = mutableMapOf<ProfileId, Instant>()

    override suspend fun refresh(
        profile: ProfileId,
        scope: RefreshScope,
    ) {
        refreshes += profile to scope
    }

    override suspend fun refreshSilences(profile: ProfileId) {
        silences += profile
    }

    override suspend fun refreshSilencesAt(
        profile: ProfileId,
        moment: Instant?,
    ) {
        if (moment == null) wakeUps -= profile else wakeUps[profile] = moment
    }
}
