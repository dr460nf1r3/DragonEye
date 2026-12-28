package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.model.ProfileData
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId

/** Records each end of a profile. */
class FakeProfileData(
    /** Runs before each record, for example to fail or to look at another store at this moment. */
    private val onForget: suspend () -> Unit = {},
) : ProfileData {
    val ends = mutableListOf<Pair<ProfileId, ProfileEnd>>()

    override suspend fun forget(
        profile: ProfileId,
        end: ProfileEnd,
    ) {
        onForget()
        ends += profile to end
    }
}
