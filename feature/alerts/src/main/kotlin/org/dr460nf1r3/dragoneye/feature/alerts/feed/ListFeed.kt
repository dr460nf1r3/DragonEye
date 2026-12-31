package org.dr460nf1r3.dragoneye.feature.alerts.feed

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import org.dr460nf1r3.dragoneye.core.model.OwnProfiles
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.has
import javax.inject.Inject
import javax.inject.Provider

/** The alerts of the active profile, or of all profiles together. */
internal class ListFeed
    @Inject
    constructor(
        private val active: AlertFeed,
        private val all: OwnProfiles,
        private val newAlerts: Provider<ProfileAlerts>,
    ) : ShownAlerts {
        private val requests = MutableStateFlow(0)
        private val parts = mutableMapOf<ProfileId, ProfileAlerts>()

        // Null while the list shows only the active profile.
        private var together: List<Profile>? = null

        override fun alertsOf(profile: ProfileId): AlertFeed.State.Loaded? =
            if (together == null) active.alertsOf(profile) else parts[profile]?.loaded

        override suspend fun hasOwner(profile: ProfileId): Boolean =
            if (together == null) active.hasOwner(profile) else all.has(profile)

        fun refresh() {
            active.refresh()
            requests.update { it + 1 }
        }

        /** A list that is [onlyActive] was opened for alerts of the active profile. */
        fun states(onlyActive: Boolean): Flow<State> =
            if (onlyActive) {
                active.states().map(State::One)
            } else {
                all.together.flatMapLatest { profiles ->
                    together = profiles
                    if (profiles == null) active.states().map(State::One) else statesOf(profiles)
                }
            }

        // Each profile loads by itself, so a server that does not answer delays no other one.
        private fun statesOf(profiles: List<Profile>): Flow<State> {
            parts.keys.retainAll(profiles.map(Profile::id).toSet())
            val states =
                profiles.map { profile ->
                    parts
                        .getOrPut(profile.id) { newAlerts.get() }
                        .states(profile, requests)
                        .map { ProfileState(profile, it) }
                }
            return combine(states) { State.Together(it.toList()) }
        }

        internal data class ProfileState(
            val profile: Profile,
            val state: AlertFeed.State,
        )

        internal sealed interface State {
            data class One(
                val state: AlertFeed.State,
            ) : State

            data class Together(
                val parts: List<ProfileState>,
            ) : State
        }
    }
