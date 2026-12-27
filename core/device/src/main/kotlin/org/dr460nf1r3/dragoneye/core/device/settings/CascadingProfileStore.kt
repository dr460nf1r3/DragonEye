package org.dr460nf1r3.dragoneye.core.device.settings

import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore

/** A profile that is deleted takes its data with it. The data goes first, so the user can repeat a failed delete. */
internal class CascadingProfileStore(
    private val store: ProfileStore,
    private vararg val deletions: suspend (ProfileId) -> Unit,
) : ProfileStore by store {
    override suspend fun delete(id: ProfileId) {
        deletions.forEach { it(id) }
        store.delete(id)
    }
}
