package org.dr460nf1r3.dragoneye.wear.phone

import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.surface.SurfaceStore
import org.dr460nf1r3.dragoneye.core.wear.WatchDebts
import javax.inject.Inject
import javax.inject.Provider

/**
 * Uses the file that already has the state of the watch. It asks for the store late, because the store needs the
 * files of the app, and these need the content for the watch.
 */
internal class StoredWatchDebts
    @Inject
    constructor(
        private val surfaces: Provider<SurfaceStore>,
    ) : WatchDebts {
        override suspend fun read(): Map<ProfileId, ReadProblem?> =
            surfaces
                .get()
                .state
                .first()
                .watchDebts

        override suspend fun update(change: (Map<ProfileId, ReadProblem?>) -> Map<ProfileId, ReadProblem?>) {
            surfaces.get().update { it.copy(watchDebts = change(it.watchDebts)) }
        }
    }
