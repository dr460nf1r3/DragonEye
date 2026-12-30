package org.dr460nf1r3.dragoneye.feature.settings.backup

import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.model.AppLockSettings
import org.dr460nf1r3.dragoneye.core.model.DeviceUnlock
import org.dr460nf1r3.dragoneye.core.model.UnlockResult
import javax.inject.Inject

/** A backup has the logins, and a restore can turn the app lock off, so both need the unlock that the lock has. */
class BackupUnlock
    @Inject
    constructor(
        private val appLock: AppLockSettings,
        private val unlock: DeviceUnlock,
    ) {
        /** Null if the user can go on. */
        suspend fun refusal(): UnlockResult.Refused? =
            if (appLock.enabled.first()) unlock.request() as? UnlockResult.Refused else null
    }
