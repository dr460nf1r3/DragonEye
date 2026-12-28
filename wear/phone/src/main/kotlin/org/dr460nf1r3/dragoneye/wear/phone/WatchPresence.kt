package org.dr460nf1r3.dragoneye.wear.phone

import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.dr460nf1r3.dragoneye.core.surface.SurfaceStore
import org.dr460nf1r3.dragoneye.core.wear.WatchFollower
import javax.inject.Inject

/** Keeps the refresh of the surfaces active for a watch, and gives a new watch the alerts at once. */
internal class WatchPresence
    @Inject
    constructor(
        private val dataLayer: PhoneDataLayer,
        private val surfaces: SurfaceStore,
        private val follower: WatchFollower,
    ) {
        /** Does not return. Without an answer of Google Play services, the last known state stays. */
        suspend fun follow() {
            dataLayer.watchChanges
                .map { dataLayer.watches()?.isNotEmpty() }
                .distinctUntilChanged()
                .collectLatest { hasWatch ->
                    if (hasWatch != null) surfaces.update { it.copy(hasWatch = hasWatch) }
                    follower.follow()
                }
        }
    }
