package org.dr460nf1r3.dragoneye.wear.phone

import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.surface.SurfaceState
import org.dr460nf1r3.dragoneye.core.surface.SurfaceStore
import org.dr460nf1r3.dragoneye.core.wear.Debts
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
        private val SurfaceState.debts get() = Debts(removals = watchDebts, updates = watchUpdates)

        override suspend fun read(): Debts =
            surfaces
                .get()
                .state
                .first()
                .debts

        override suspend fun update(change: (Debts) -> Debts) {
            surfaces.get().update { state ->
                val debts = change(state.debts)
                state.copy(watchDebts = debts.removals, watchUpdates = debts.updates)
            }
        }
    }
