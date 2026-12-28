package org.dr460nf1r3.dragoneye.core.wear

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import org.dr460nf1r3.dragoneye.core.model.AppLockSettings
import org.dr460nf1r3.dragoneye.core.model.ProfileLogins
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import javax.inject.Inject

public class WatchSources
    @Inject
    constructor(
        profiles: ProfileStore,
        lock: AppLockSettings,
        internal val logins: ProfileLogins,
    ) {
        internal val facts: Flow<WatchFacts> =
            combine(profiles.profiles, profiles.active, lock.enabled) { all, active, isAppLocked ->
                WatchFacts(profiles = all, active = active?.id, isAppLocked = isAppLocked)
            }.distinctUntilChanged()
    }
