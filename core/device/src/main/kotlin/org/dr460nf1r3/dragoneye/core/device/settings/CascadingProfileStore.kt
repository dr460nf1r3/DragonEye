package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.model.KeptContent
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore

/**
 * A profile that is deleted takes its data with it. A profile that moves to another Grafana loses what
 * [forgetGrafana] deletes and its [contents], with each login method. The data goes first, so the user can repeat a
 * change that failed. It goes again after the change, because until then an answer for the old profile is valid and
 * can be saved.
 */
internal class CascadingProfileStore(
    private val store: ProfileStore,
    private val contents: Set<KeptContent>,
    private val forgetGrafana: suspend (ProfileId) -> Unit,
    private vararg val deletions: suspend (ProfileId) -> Unit,
) : ProfileStore by store {
    override suspend fun save(profile: Profile) = forgetIfMoved(profile.id, { profile }) { store.save(profile) }

    override suspend fun update(
        id: ProfileId,
        change: (Profile) -> Profile,
    ): Profile? = forgetIfMoved(id, change) { store.update(id, change) }

    override suspend fun delete(id: ProfileId) {
        deleteData(id)
        store.delete(id)
        deleteData(id)
    }

    private suspend fun <T> forgetIfMoved(
        id: ProfileId,
        change: (Profile) -> Profile,
        write: suspend () -> T,
    ): T {
        val old = store.profiles.first().find { it.id == id }
        val isMoved = old != null && old.grafanaUrl != change(old).grafanaUrl
        if (isMoved) forgetContent(id)
        return write().also { if (isMoved) forgetContent(id) }
    }

    private suspend fun deleteData(id: ProfileId) {
        forgetContent(id)
        deletions.forEach { it(id) }
    }

    private suspend fun forgetContent(id: ProfileId) {
        forgetGrafana(id)
        contents.forEach { it.forget(id, problem = null) }
    }
}
