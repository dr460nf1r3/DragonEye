package org.dr460nf1r3.dragoneye.core.device.settings

import androidx.datastore.core.DataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.model.PendingEnd
import org.dr460nf1r3.dragoneye.core.surface.SurfaceState
import org.dr460nf1r3.dragoneye.core.surface.SurfaceStore
import org.dr460nf1r3.dragoneye.core.surface.after

internal class FileSurfaceStore(
    private val file: DataStore<SurfaceState>,
    private val pending: Flow<Set<PendingEnd>>,
) : SurfaceStore {
    override val state: Flow<SurfaceState> = combine(file.data, pending) { stored, ends -> stored.afterAll(ends) }

    override suspend fun update(change: suspend (SurfaceState) -> SurfaceState) {
        file.updateData { change(it.afterAll(pending.first())) }
    }

    private fun SurfaceState.afterAll(ends: Set<PendingEnd>): SurfaceState =
        ends.fold(this) { left, (profile, end) -> left.after(profile, end) }
}
