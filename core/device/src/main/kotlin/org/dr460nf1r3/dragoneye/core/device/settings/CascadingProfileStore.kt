package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.model.AllProfileData
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore

/**
 * A profile that is deleted takes its data with it, and so does one that moves to another Grafana, with each login
 * method. The data goes first, so the user can repeat a change that failed. It goes again after the change, because
 * until then an answer of the old Grafana is valid and can be saved.
 */
internal class CascadingProfileStore(
    private val store: ProfileStore,
    private val data: AllProfileData,
) : ProfileStore by store {
    override suspend fun save(profile: Profile) {
        val old = store.profiles.first().find { it.id == profile.id }
        val isMoved = old != null && old.grafanaUrl != profile.grafanaUrl
        if (isMoved) data.forget(profile.id, ProfileEnd.MOVED)
        store.save(profile)
        if (isMoved) data.forget(profile.id, ProfileEnd.MOVED)
    }

    override suspend fun delete(id: ProfileId) {
        data.forget(id, ProfileEnd.DELETED)
        store.delete(id)
        data.forget(id, ProfileEnd.DELETED)
    }
}
