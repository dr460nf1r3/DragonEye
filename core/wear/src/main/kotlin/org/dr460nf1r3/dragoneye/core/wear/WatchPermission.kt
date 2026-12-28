package org.dr460nf1r3.dragoneye.core.wear

import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.model.AppLockSettings
import org.dr460nf1r3.dragoneye.core.notify.NotificationStore
import javax.inject.Inject

/** Whether the watch can change alerts. It does not ask for the lock of the phone, because the watch has one too. */
public class WatchPermission
    @Inject
    constructor(
        private val appLock: AppLockSettings,
        private val store: NotificationStore,
    ) {
        internal suspend fun refusalFor(lock: WatchLock): Refusal? =
            when {
                appLock.enabled.first() -> Refusal.APP_LOCKED
                !store.rules.first().areWatchActionsEnabled -> Refusal.TURNED_OFF
                lock == WatchLock.LOCKED -> Refusal.WATCH_LOCKED
                lock == WatchLock.NOT_SET_UP -> Refusal.WATCH_WITHOUT_LOCK
                else -> null
            }
    }
