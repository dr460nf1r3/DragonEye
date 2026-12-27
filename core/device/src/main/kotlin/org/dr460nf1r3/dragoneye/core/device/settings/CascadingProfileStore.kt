package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore

/**
 * A profile that is deleted takes its data with it. A profile that moves to another Grafana loses what [forgetGrafana]
 * deletes, with each login method. The data goes first, so the user can repeat a change that failed.
 */
internal class CascadingProfileStore(
    private val store: ProfileStore,
    private val forgetGrafana: suspend (ProfileId) -> Unit,
    private vararg val deletions: suspend (ProfileId) -> Unit,
) : ProfileStore by store {
    override suspend fun save(profile: Profile) {
        val old = store.profiles.first().find { it.id == profile.id }
        if (old != null && old.grafanaUrl != profile.grafanaUrl) forgetGrafana(profile.id)
        store.save(profile)
    }

    override suspend fun delete(id: ProfileId) {
        forgetGrafana(id)
        deletions.forEach { it(id) }
        store.delete(id)
    }
}
