package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.surface.SurfaceWork
import java.time.Duration

class FakeSurfaceWork : SurfaceWork {
    var isRepeated = false
        private set
    var refreshes = 0
        private set

    /** The wait of the last call. */
    var redrawWait: Duration? = null
        private set

    override suspend fun repeat(isNeeded: Boolean) {
        isRepeated = isNeeded
    }

    override suspend fun refreshNow() {
        refreshes++
    }

    override suspend fun redrawAfter(wait: Duration) {
        redrawWait = wait
    }
}
