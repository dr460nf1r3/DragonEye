package org.dr460nf1r3.dragoneye.core.auth.owner

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.auth.loginNames
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileStore

/** The active [profile], or null if there is none, with its [owner]. */
public data class OwnedProfile(
    public val profile: Profile?,
    public val owner: ScreenOwner,
)

/** The active profile each time that it or its user changes. */
@OptIn(ExperimentalCoroutinesApi::class)
public fun ProfileStore.owned(sessions: Sessions): Flow<OwnedProfile> =
    active.distinctUntilChanged().flatMapLatest { profile ->
        if (profile == null) flowOf(OwnedProfile(profile = null, owner = ScreenOwner())) else profile.owned(sessions)
    }

/** All profiles each time that one of them or its user changes, in the order of the settings. */
@OptIn(ExperimentalCoroutinesApi::class)
public fun ProfileStore.allOwned(sessions: Sessions): Flow<List<OwnedProfile>> =
    profiles.distinctUntilChanged().flatMapLatest { all ->
        if (all.isEmpty()) flowOf(emptyList()) else combine(all.map { it.owned(sessions) }) { it.toList() }
    }

private fun Profile.owned(sessions: Sessions): Flow<OwnedProfile> =
    sessions.loginNames(id).map { OwnedProfile(this, ScreenOwner(profile = id, server = grafanaUrl, user = it)) }
