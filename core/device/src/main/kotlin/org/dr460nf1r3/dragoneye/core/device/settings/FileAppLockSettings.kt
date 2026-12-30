package org.dr460nf1r3.dragoneye.core.device.settings

import androidx.datastore.core.DataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.dr460nf1r3.dragoneye.core.model.AppLockSettings
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome

internal class FileAppLockSettings(
    private val file: DataStore<StoredAppLock>,
    private val logger: Logger,
) : AppLockSettings {
    override val enabled: Flow<Boolean> = file.data.map { it.isEnabled }.distinctUntilChanged()

    override suspend fun setEnabled(value: Boolean) {
        file.updateData { StoredAppLock(isEnabled = value) }
    }

    /** The same as [setEnabled] for a caller that must know of a failure. */
    suspend fun replace(isEnabled: Boolean): Outcome<Unit> =
        file.save(logger, "setting of the app lock") { StoredAppLock(isEnabled) }
}
