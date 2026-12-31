package org.dr460nf1r3.dragoneye.core.auth.owner

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.model.AlertListSettings
import org.dr460nf1r3.dragoneye.core.model.OwnProfiles
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.model.togetherIn

/** Has the rule of [GuardedProfile] for each profile by itself. Create one for each view model. */
public class GuardedProfiles(
    profiles: ProfileStore,
    sessions: Sessions,
    settings: AlertListSettings,
    scope: CoroutineScope,
) : OwnProfiles {
    // Null after another owner followed. A profile that is new gets its first owner here.
    private val lasts = MutableStateFlow(emptyMap<ProfileId, ScreenOwner?>())

    override val together: Flow<List<Profile>?> =
        combine(settings.togetherIn(profiles.profiles), profiles.allOwned(sessions)) { shown, all ->
            val owned = all.filter { it.profile != null && isOf(it.profile.id, it.owner) }.map { it.profile }
            shown?.filter(owned::contains)
        }.distinctUntilChanged()

    init {
        scope.launch { together.first() }
    }

    private fun isOf(
        profile: ProfileId,
        next: ScreenOwner,
    ): Boolean {
        val owners =
            lasts.updateAndGet { known ->
                val last = if (profile in known) known[profile] else ScreenOwner()
                known + (profile to last?.takeUnless { it.isReplacedBy(next) }?.followedBy(next))
            }
        return owners[profile] != null
    }
}
