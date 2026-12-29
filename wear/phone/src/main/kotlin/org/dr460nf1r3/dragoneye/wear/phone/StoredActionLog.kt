package org.dr460nf1r3.dragoneye.wear.phone

import org.dr460nf1r3.dragoneye.core.surface.SurfaceStore
import org.dr460nf1r3.dragoneye.core.wear.ActionLog
import java.time.Instant
import javax.inject.Inject

/** Uses the file that already has the state of the watch. */
internal class StoredActionLog
    @Inject
    constructor(
        private val surfaces: SurfaceStore,
    ) : ActionLog {
        override suspend fun add(
            id: String,
            until: Instant,
            now: Instant,
        ): Boolean {
            var isNew = false
            surfaces.update { state ->
                val valid = state.watchActions.filterValues { it >= now }
                isNew = id !in valid
                state.copy(watchActions = valid + (id to until))
            }
            return isNew
        }
    }
