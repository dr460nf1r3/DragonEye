package org.dr460nf1r3.dragoneye.core.alerts

import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.model.AppLockSettings
import org.dr460nf1r3.dragoneye.core.model.DeviceUnlock
import org.dr460nf1r3.dragoneye.core.model.UnlockResult

/** Decides if a tap is enough to confirm a silence of many alerts. With the app lock on, it needs an unlock. */
public class ConfirmationGuard(
    private val appLock: AppLockSettings,
    private val unlock: DeviceUnlock,
) {
    internal suspend fun check(): UnlockResult =
        if (appLock.enabled.first()) unlock.request() else UnlockResult.Unlocked
}
