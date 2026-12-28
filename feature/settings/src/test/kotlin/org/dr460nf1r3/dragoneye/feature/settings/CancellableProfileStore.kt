package org.dr460nf1r3.dragoneye.feature.settings

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore

/** Changes nothing for a screen that is closed, like a real file. */
internal class CancellableProfileStore(
    private val store: ProfileStore,
) : ProfileStore by store {
    override suspend fun save(profile: Profile): Outcome<Unit> {
        currentCoroutineContext().ensureActive()
        return store.save(profile)
    }

    override suspend fun delete(id: ProfileId): Outcome<Unit> {
        currentCoroutineContext().ensureActive()
        return store.delete(id)
    }
}
