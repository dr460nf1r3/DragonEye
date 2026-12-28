package org.dr460nf1r3.dragoneye.core.auth.owner

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.model.OwnProfile
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileStore

/** Belongs to the owner at its creation, which the [scope] reads. Create one for each view model. */
public class GuardedProfile(
    profiles: ProfileStore,
    sessions: Sessions,
    scope: CoroutineScope,
) : OwnProfile {
    // Null after another owner followed.
    private val last = MutableStateFlow<ScreenOwner?>(ScreenOwner())

    override val profile: Flow<Profile?> =
        profiles.owned(sessions).map { (profile, owner) -> profile.takeIf { isOf(owner) } }.distinctUntilChanged()

    init {
        scope.launch { profile.first() }
    }

    private fun isOf(next: ScreenOwner): Boolean =
        last.updateAndGet { it?.takeUnless { last -> last.isReplacedBy(next) }?.followedBy(next) } != null
}
