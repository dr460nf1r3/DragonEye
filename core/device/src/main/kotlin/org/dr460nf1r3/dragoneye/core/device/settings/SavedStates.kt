package org.dr460nf1r3.dragoneye.core.device.settings

import androidx.datastore.core.DataStore
import kotlinx.coroutines.flow.map
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId

private const val CONTENT = "states of the profiles"

/** The way of the states in one [file] into a backup and from it. */
internal class SavedStates<F, T : Any>(
    private val file: DataStore<F>,
    private val logger: Logger,
    private val states: (F) -> Map<ProfileId, T>,
    private val with: (F, Map<ProfileId, T>) -> F,
) {
    /** Null if nobody changed the state of the [profile]. */
    suspend fun read(profile: ProfileId): Outcome<T?> = file.data.map { states(it)[profile] }.read(logger, CONTENT)

    /** For a restored [profile], which gets its place in the list of the profiles only after its state. */
    suspend fun add(
        profile: ProfileId,
        state: T,
    ): Outcome<Unit> = file.save(logger, CONTENT) { with(it, states(it) + (profile to state)) }
}
