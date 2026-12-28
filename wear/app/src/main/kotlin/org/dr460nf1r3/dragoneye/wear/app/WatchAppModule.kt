package org.dr460nf1r3.dragoneye.wear.app

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import org.dr460nf1r3.dragoneye.wear.app.action.KeyguardScreenLock
import org.dr460nf1r3.dragoneye.wear.app.action.ScreenLock
import java.time.Clock

@Module
@InstallIn(SingletonComponent::class)
internal interface WatchAppModule {
    @Binds
    fun screenLock(keyguard: KeyguardScreenLock): ScreenLock

    companion object {
        @Provides
        fun clock(): Clock = Clock.systemUTC()
    }
}
