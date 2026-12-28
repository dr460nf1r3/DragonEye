package org.dr460nf1r3.dragoneye.core.model

import kotlinx.coroutines.flow.Flow

/** Whether the app asks for a biometric or the device credential when it opens. */
public interface AppLockSettings {
    public val enabled: Flow<Boolean>

    public suspend fun setEnabled(value: Boolean)
}
