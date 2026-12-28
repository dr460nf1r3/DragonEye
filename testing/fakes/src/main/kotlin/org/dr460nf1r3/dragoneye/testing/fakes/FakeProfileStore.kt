package org.dr460nf1r3.dragoneye.testing.fakes

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.model.StackError

class FakeProfileStore(
    vararg initial: Profile,
) : ProfileStore {
    /** Each change fails with this error while it is not null. */
    var error: StackError? = null
    private val state = MutableStateFlow(Stored(initial.toList(), initial.firstOrNull()?.id))

    override val profiles: Flow<List<Profile>> = state.map { it.profiles }

    override val active: Flow<Profile?> = state.map { stored -> stored.profiles.find { it.id == stored.active } }

    override suspend fun save(profile: Profile): Outcome<Unit> =
        error.orElse {
            state.update { stored ->
                val isKnown = stored.profiles.any { it.id == profile.id }
                if (isKnown) {
                    stored.change(profile.id) { profile }
                } else {
                    Stored(stored.profiles + profile, stored.active ?: profile.id)
                }
            }
        }

    override suspend fun update(
        id: ProfileId,
        change: (Profile) -> Profile,
    ): Outcome<Profile?> = error.orElse { state.updateAndGet { it.change(id, change) }.profiles.find { it.id == id } }

    override suspend fun activate(id: ProfileId) {
        state.update { stored ->
            stored.copy(active = stored.profiles.map { it.id }.find { it == id } ?: stored.active)
        }
    }

    override suspend fun delete(id: ProfileId): Outcome<Unit> =
        error.orElse {
            state.update { stored ->
                val profiles = stored.profiles.filterNot { it.id == id }
                Stored(profiles, stored.active.takeIf { it != id } ?: profiles.firstOrNull()?.id)
            }
        }

    private data class Stored(
        val profiles: List<Profile>,
        val active: ProfileId?,
    )

    private fun Stored.change(
        id: ProfileId,
        change: (Profile) -> Profile,
    ) = copy(profiles = profiles.map { if (it.id == id) change(it) else it })
}
