package org.dr460nf1r3.dragoneye.push.notifications

import android.app.KeyguardManager
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.model.AppLockSettings
import org.dr460nf1r3.dragoneye.core.notify.NotificationAction
import org.dr460nf1r3.dragoneye.core.notify.NotificationStore
import org.dr460nf1r3.dragoneye.core.notify.needsUnlock
import javax.inject.Inject

/** Asks the rules of the user with the state of the phone. */
internal class ActionPermission
    @Inject
    constructor(
        @ApplicationContext context: Context,
        private val store: NotificationStore,
        private val appLock: AppLockSettings,
    ) {
        private val keyguard = context.getSystemService(KeyguardManager::class.java)

        suspend fun needsUnlock(action: NotificationAction): Boolean =
            store.rules.first().needsUnlock(action, isAppLockEnabled = appLock.enabled.first())

        suspend fun isRefused(action: NotificationAction): Boolean = keyguard.isDeviceLocked && needsUnlock(action)
    }
