package org.dr460nf1r3.dragoneye.testing.fakes

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStates
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.model.StackError

open class FakeProfileStates<T>(
    private val default: T,
    /** Each profile is known if it is null. */
    private val profiles: ProfileStore? = null,
) : ProfileStates<T> {
    /** Each change fails with this error while it is not null. */
    var error: StackError? = null
    private val states = MutableStateFlow(emptyMap<ProfileId, T>())

    override fun state(profile: ProfileId): Flow<T> = states.map { it[profile] ?: default }

    override suspend fun updateState(
        profile: ProfileId,
        change: (T) -> T,
    ): Outcome<Unit> =
        (if (isKnown(profile)) error else StackError.StorageFailed).orElse {
            states.update { it + (profile to change(it[profile] ?: default)) }
        }

    private suspend fun isKnown(profile: ProfileId) =
        profiles == null || profiles.profiles.first().any { it.id == profile }
}
