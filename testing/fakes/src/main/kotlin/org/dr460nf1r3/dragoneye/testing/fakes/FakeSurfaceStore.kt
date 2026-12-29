package org.dr460nf1r3.dragoneye.testing.fakes

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import org.dr460nf1r3.dragoneye.core.surface.SurfaceState
import org.dr460nf1r3.dragoneye.core.surface.SurfaceStore
import java.io.IOException

class FakeSurfaceStore(
    initial: SurfaceState = SurfaceState(),
) : SurfaceStore {
    /** Each write fails while it is true. */
    var isFull = false
    override val state = MutableStateFlow(initial)

    override suspend fun update(change: suspend (SurfaceState) -> SurfaceState) {
        if (isFull) throw IOException("The storage is full")
        state.update { change(it) }
    }
}
