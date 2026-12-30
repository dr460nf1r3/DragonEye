package org.dr460nf1r3.dragoneye.core.device.settings

import androidx.datastore.core.DataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileData
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.model.then

internal class FileProfileStore(
    private val file: DataStore<StoredProfiles>,
    private val logger: Logger,
) : ProfileStore,
    ProfileData {
    override val profiles: Flow<List<Profile>> = file.data.map { it.profiles }.distinctUntilChanged()

    override val active: Flow<Profile?> =
        file.data.map { stored -> stored.profiles.find { it.id == stored.active } }.distinctUntilChanged()

    override suspend fun save(profile: Profile): Outcome<Unit> =
        write { stored ->
            val position = stored.profiles.indexOfFirst { it.id == profile.id }
            val profiles = stored.profiles.toMutableList()
            if (position < 0) profiles += profile else profiles[position] = profile
            stored.copy(profiles = profiles.toList(), active = stored.active ?: profile.id)
        }

    override suspend fun update(
        id: ProfileId,
        change: (Profile) -> Profile,
    ): Outcome<Profile?> {
        var written: Profile? = null
        return write { stored ->
            val profiles = stored.profiles.map { if (it.id == id) change(it) else it }
            written = profiles.find { it.id == id }
            stored.copy(profiles = profiles)
        }.then { Outcome.Success(written) }
    }

    override suspend fun activate(id: ProfileId): Outcome<Unit> =
        write { stored -> if (stored.profiles.any { it.id == id }) stored.copy(active = id) else stored }

    override suspend fun delete(id: ProfileId) {
        remove(id)
    }

    override suspend fun forget(
        profile: ProfileId,
        end: ProfileEnd,
    ): Outcome<Unit> = if (end == ProfileEnd.DELETED) remove(profile) else Outcome.Success(Unit)

    /** The mark of the last [replaceAll]. */
    suspend fun lastRestore(): Outcome<String?> = file.data.map { it.restore }.read(logger, "profiles")

    /** Nothing tells the stores of the profiles that are gone, so the caller must end them. */
    suspend fun replaceAll(
        profiles: List<Profile>,
        active: ProfileId?,
        restore: String,
    ): Outcome<Unit> = write { StoredProfiles(profiles = profiles, active = active, restore = restore) }

    private suspend fun remove(id: ProfileId): Outcome<Unit> =
        write { stored ->
            val remaining = stored.profiles.filter { it.id != id }
            val active = if (stored.active == id) remaining.firstOrNull()?.id else stored.active
            stored.copy(profiles = remaining, active = active)
        }

    private suspend fun write(change: (StoredProfiles) -> StoredProfiles): Outcome<Unit> =
        file.save(logger, "profiles") { change(it) }
}
