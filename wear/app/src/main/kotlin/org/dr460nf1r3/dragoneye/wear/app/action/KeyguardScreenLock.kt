package org.dr460nf1r3.dragoneye.wear.app.action

import android.app.KeyguardManager
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import org.dr460nf1r3.dragoneye.core.wear.WatchLock
import javax.inject.Inject

internal class KeyguardScreenLock
    @Inject
    constructor(
        @ApplicationContext context: Context,
    ) : ScreenLock {
        private val keyguard = context.getSystemService(KeyguardManager::class.java)

        override fun state(): WatchLock =
            when {
                !keyguard.isDeviceSecure -> WatchLock.NOT_SET_UP
                keyguard.isDeviceLocked -> WatchLock.LOCKED
                else -> WatchLock.UNLOCKED
            }
    }
