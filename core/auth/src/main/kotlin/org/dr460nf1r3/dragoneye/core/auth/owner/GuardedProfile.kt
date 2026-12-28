package org.dr460nf1r3.dragoneye.core.auth.owner

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.updateAndGet
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.model.OwnProfile
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileStore

/** Belongs to the first owner that a collector sees. Create one for each view model. */
public class GuardedProfile(
    profiles: ProfileStore,
    sessions: Sessions,
) : OwnProfile {
    // Null after another owner followed.
    private val last = MutableStateFlow<ScreenOwner?>(ScreenOwner())

    override val profile: Flow<Profile?> =
        profiles.owned(sessions).map { (profile, owner) -> profile.takeIf { isOf(owner) } }.distinctUntilChanged()

    private fun isOf(next: ScreenOwner): Boolean =
        last.updateAndGet { it?.takeUnless { last -> last.isReplacedBy(next) }?.followedBy(next) } != null
}
