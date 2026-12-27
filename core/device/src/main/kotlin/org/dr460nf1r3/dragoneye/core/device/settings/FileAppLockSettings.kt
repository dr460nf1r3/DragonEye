package org.dr460nf1r3.dragoneye.core.device.settings

import androidx.datastore.core.DataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.dr460nf1r3.dragoneye.core.model.AppLockSettings

internal class FileAppLockSettings(
    private val file: DataStore<StoredAppLock>,
) : AppLockSettings {
    override val enabled: Flow<Boolean> = file.data.map { it.isEnabled }.distinctUntilChanged()

    override suspend fun setEnabled(value: Boolean) {
        file.updateData { StoredAppLock(isEnabled = value) }
    }
}
