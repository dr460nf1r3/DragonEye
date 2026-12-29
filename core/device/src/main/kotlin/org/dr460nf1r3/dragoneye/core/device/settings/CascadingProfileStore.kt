package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.model.AllProfileData
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.PendingEnd
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore

/**
 * A profile that is deleted takes its data with it, and so does one that moves to another Grafana, with each login
 * method. A profile whose deletion is in the pending [ends] is already gone for the app, although a part of it can
 * still be on the phone.
 */
internal class CascadingProfileStore(
    private val store: ProfileStore,
    private val data: AllProfileData,
    ends: Flow<Set<PendingEnd>>,
) : ProfileStore by store {
    override val profiles: Flow<List<Profile>> =
        combine(store.profiles, ends) { all, pending ->
            all.filterNot { ProfileEnd.DELETED in pending.endsOf(it.id) }
        }.distinctUntilChanged()

    override val active: Flow<Profile?> =
        combine(store.active, profiles) { active, shown ->
            active?.let { shown.find { profile -> profile.id == it.id } ?: shown.firstOrNull() }
        }.distinctUntilChanged()

    override suspend fun save(profile: Profile): Outcome<Unit> =
        endingIfMoved(profile.id, { profile }) { store.save(profile) }

    override suspend fun update(
        id: ProfileId,
        change: (Profile) -> Profile,
    ): Outcome<Profile?> = endingIfMoved(id, change) { store.update(id, change) }

    override suspend fun delete(id: ProfileId) {
        data.end(id, ProfileEnd.DELETED) { Outcome.Success(store.delete(id)) }
    }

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
