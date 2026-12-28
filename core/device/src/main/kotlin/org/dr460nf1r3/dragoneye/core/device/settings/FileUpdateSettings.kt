package org.dr460nf1r3.dragoneye.core.device.settings

import androidx.datastore.core.DataStore
import kotlinx.coroutines.flow.Flow
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.update.UpdateSettings
import org.dr460nf1r3.dragoneye.core.update.UpdateState

internal class FileUpdateSettings(
    private val file: DataStore<UpdateState>,
    private val logger: Logger,
) : UpdateSettings {
    override val state: Flow<UpdateState> = file.data

    override suspend fun update(change: (UpdateState) -> UpdateState): Outcome<Unit> =
        file.save(logger, "update settings", change)
}
