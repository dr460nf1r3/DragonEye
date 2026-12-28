package org.dr460nf1r3.dragoneye.testing.fakes

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import org.dr460nf1r3.dragoneye.core.surface.SurfaceState
import org.dr460nf1r3.dragoneye.core.surface.SurfaceStore

class FakeSurfaceStore(
    initial: SurfaceState = SurfaceState(),
) : SurfaceStore {
    override val state = MutableStateFlow(initial)

    override suspend fun update(change: suspend (SurfaceState) -> SurfaceState) {
        state.update { change(it) }
    }
}
