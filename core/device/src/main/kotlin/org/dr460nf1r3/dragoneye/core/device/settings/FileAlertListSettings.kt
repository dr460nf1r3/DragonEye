package org.dr460nf1r3.dragoneye.core.device.settings

import androidx.datastore.core.DataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.dr460nf1r3.dragoneye.core.model.AlertListSettings
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome

internal class FileAlertListSettings(
    private val file: DataStore<StoredAlertList>,
    private val logger: Logger,
) : AlertListSettings {
    override val hasAllProfiles: Flow<Boolean> = file.data.map { it.hasAllProfiles }.distinctUntilChanged()

    override suspend fun setAllProfiles(hasAll: Boolean): Outcome<Unit> =
        file.save(logger, "settings of the alert list") { StoredAlertList(hasAll) }
}
