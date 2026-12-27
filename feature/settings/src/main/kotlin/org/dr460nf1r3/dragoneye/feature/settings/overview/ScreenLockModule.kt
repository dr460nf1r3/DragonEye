package org.dr460nf1r3.dragoneye.feature.settings.overview

import android.app.KeyguardManager
import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
internal object ScreenLockModule {
    @Provides
    fun screenLock(
        @ApplicationContext context: Context,
    ): ScreenLock {
        val keyguard = context.getSystemService(KeyguardManager::class.java)
        return ScreenLock { keyguard.isDeviceSecure }
    }
}
