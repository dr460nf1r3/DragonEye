package org.dr460nf1r3.dragoneye.core.device.settings

import androidx.datastore.core.DataStore
import kotlinx.coroutines.flow.Flow
import org.dr460nf1r3.dragoneye.core.logs.LogSettings
import org.dr460nf1r3.dragoneye.core.logs.LogSettingsStore
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome

internal class FileLogSettingsStore(
    private val file: DataStore<LogSettings>,
    private val logger: Logger,
) : LogSettingsStore {
    override val settings: Flow<LogSettings> = file.data

    override suspend fun update(change: (LogSettings) -> LogSettings): Outcome<Unit> =
        file.save(logger, "settings of the logs", change)
}
