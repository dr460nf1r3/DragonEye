package org.dr460nf1r3.dragoneye.testing.fakes

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore

class FakeProfileStore(
    vararg initial: Profile,
) : ProfileStore {
    private val state = MutableStateFlow(Stored(initial.toList(), initial.firstOrNull()?.id))

    override val profiles: Flow<List<Profile>> = state.map { it.profiles }

    override val active: Flow<Profile?> = state.map { stored -> stored.profiles.find { it.id == stored.active } }

    override suspend fun save(profile: Profile) {
        state.update { stored ->
            val isKnown = stored.profiles.any { it.id == profile.id }
            val profiles =
                if (isKnown) {
                    stored.profiles.map { if (it.id == profile.id) profile else it }
                } else {
                    stored.profiles + profile
                }
            Stored(profiles, stored.active ?: profile.id)
        }
    }

    override suspend fun activate(id: ProfileId) {
        state.update { stored ->
            stored.copy(active = stored.profiles.map { it.id }.find { it == id } ?: stored.active)
        }
    }

    override suspend fun delete(id: ProfileId) {
        state.update { stored ->
            val profiles = stored.profiles.filterNot { it.id == id }
            Stored(profiles, stored.active.takeIf { it != id } ?: profiles.firstOrNull()?.id)
        }
    }

    private data class Stored(
        val profiles: List<Profile>,
        val active: ProfileId?,
    )
}
