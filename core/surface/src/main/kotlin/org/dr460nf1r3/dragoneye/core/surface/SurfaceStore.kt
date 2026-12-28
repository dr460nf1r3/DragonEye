package org.dr460nf1r3.dragoneye.core.surface

import kotlinx.coroutines.flow.Flow

public interface SurfaceStore {
    public val state: Flow<SurfaceState>

    public suspend fun update(change: suspend (SurfaceState) -> SurfaceState)
}
