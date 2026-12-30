package org.dr460nf1r3.dragoneye.feature.settings.overview

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore

data class ProfileSummary(
    val id: ProfileId,
    val name: String,
    val isActive: Boolean,
    val session: SessionState,
)

/** All profiles in their order, each with the state of its login. It only reads what is on the phone. */
internal fun ProfileStore.summaries(sessions: Sessions): Flow<List<ProfileSummary>> =
    combine(profiles, active, ::Pair).flatMapLatest { (all, active) ->
        if (all.isEmpty()) {
            flowOf(emptyList())
        } else {
            combine(all.map { sessions.summary(it, isActive = it.id == active?.id) }) { it.toList() }
        }
    }

private fun Sessions.summary(
    profile: Profile,
    isActive: Boolean,
): Flow<ProfileSummary> =
    state(profile.id).map { session ->
        ProfileSummary(id = profile.id, name = profile.name, isActive = isActive, session = session)
    }
