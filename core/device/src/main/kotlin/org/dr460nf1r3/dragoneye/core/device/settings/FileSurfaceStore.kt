package org.dr460nf1r3.dragoneye.core.device.settings

import androidx.datastore.core.DataStore
import kotlinx.coroutines.flow.Flow
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.surface.SurfaceState
import org.dr460nf1r3.dragoneye.core.surface.SurfaceStore
import org.dr460nf1r3.dragoneye.core.surface.forget

internal class FileSurfaceStore(
    private val file: DataStore<SurfaceState>,
) : SurfaceStore {
    override val state: Flow<SurfaceState> = file.data

    override suspend fun update(change: suspend (SurfaceState) -> SurfaceState) {
        file.updateData { change(it) }
    }

    suspend fun delete(profile: ProfileId) = update { it.forget(profile) }
}
