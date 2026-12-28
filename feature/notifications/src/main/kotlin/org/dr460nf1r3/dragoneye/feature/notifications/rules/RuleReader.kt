package org.dr460nf1r3.dragoneye.feature.notifications.rules

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import org.dr460nf1r3.dragoneye.core.model.AppLockSettings
import org.dr460nf1r3.dragoneye.core.notify.NotificationStore
import org.dr460nf1r3.dragoneye.core.surface.SurfaceStore
import javax.inject.Inject

internal class RuleReader
    @Inject
    constructor(
        store: NotificationStore,
        appLock: AppLockSettings,
        surfaces: SurfaceStore,
    ) {
        val state: Flow<RuleState> =
            combine(store.rules, appLock.enabled, surfaces.state) { rules, isAppLockEnabled, state ->
                RuleState(rules = rules, isAppLockEnabled = isAppLockEnabled, hasWatch = state.hasWatch)
            }
    }
