package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.model.AllProfileData
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore

/**
 * A profile that is deleted takes its data with it, and so does one that moves to another Grafana, with each login
 * method. A store that cannot delete its data does not keep the profile, and [AllProfileData] repeats the deletion.
 */
internal class CascadingProfileStore(
    private val store: ProfileStore,
    private val data: AllProfileData,
) : ProfileStore by store {
    override suspend fun save(profile: Profile): Outcome<Unit> =
        endingIfMoved(profile.id, { profile }) { store.save(profile) }

    override suspend fun update(
        id: ProfileId,
        change: (Profile) -> Profile,
    ): Outcome<Profile?> = endingIfMoved(id, change) { store.update(id, change) }

    override suspend fun delete(id: ProfileId): Outcome<Unit> = data.end(id, ProfileEnd.DELETED) { store.delete(id) }

    private suspend fun <T> endingIfMoved(
        id: ProfileId,
        change: (Profile) -> Profile,
        write: suspend () -> Outcome<T>,
    ): Outcome<T> {
        val old = store.profiles.first().find { it.id == id }
        val isMoved = old != null && old.grafanaUrl != change(old).grafanaUrl
        return if (isMoved) data.end(id, ProfileEnd.MOVED, write) else write()
    }
}
