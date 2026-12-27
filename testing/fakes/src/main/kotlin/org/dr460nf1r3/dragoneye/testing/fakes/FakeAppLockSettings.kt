package org.dr460nf1r3.dragoneye.testing.fakes

import kotlinx.coroutines.flow.MutableStateFlow
import org.dr460nf1r3.dragoneye.core.model.AppLockSettings

class FakeAppLockSettings(
    isEnabled: Boolean = false,
) : AppLockSettings {
    override val enabled = MutableStateFlow(isEnabled)

    override suspend fun setEnabled(value: Boolean) {
        enabled.value = value
    }
}
