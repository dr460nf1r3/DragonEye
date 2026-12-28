package org.dr460nf1r3.dragoneye.testing.fakes

import kotlinx.coroutines.flow.MutableStateFlow
import org.dr460nf1r3.dragoneye.core.kept.OfflineStore
import org.dr460nf1r3.dragoneye.core.kept.ProfileOffline
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileOwners
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.ownerOf

class FakeOfflineStore(
    profiles: ProfileStore? = null,
    /** Nobody checks the owner if it is null. */
    private val owners: ProfileOwners? = null,
) : FakeProfileStates<ProfileOffline>(ProfileOffline(), profiles),
    OfflineStore {
    override val enabled = MutableStateFlow(true)

    override suspend fun note(
        profile: Profile,
        owner: String,
        change: (ProfileOffline) -> ProfileOffline,
    ): Outcome<Unit> {
        val isOwner = owners == null || owners.ownerOf(profile) == owner
        return if (isOwner) updateState(profile.id, change) else Outcome.Failure(StackError.SignedOut)
    }

    override suspend fun setEnabled(value: Boolean): Outcome<Unit> = error.orElse { enabled.value = value }
}
