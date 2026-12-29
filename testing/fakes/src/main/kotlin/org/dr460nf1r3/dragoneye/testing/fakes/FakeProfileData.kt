package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileData
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError

/** Records each end of a profile. */
class FakeProfileData(
    /** Runs before each record, for example to look at another store at this moment. */
    private val onForget: suspend () -> Unit = {},
) : ProfileData {
    /** The data is left while it is true. */
    var isFailing = false
    val ends = mutableListOf<Pair<ProfileId, ProfileEnd>>()

    override suspend fun forget(
        profile: ProfileId,
        end: ProfileEnd,
    ): Outcome<Unit> {
        onForget()
        ends += profile to end
        return if (isFailing) Outcome.Failure(StackError.StorageFailed) else Outcome.Success(Unit)
    }
}
