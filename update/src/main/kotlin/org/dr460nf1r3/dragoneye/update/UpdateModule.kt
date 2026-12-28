package org.dr460nf1r3.dragoneye.update

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import org.dr460nf1r3.dragoneye.core.update.InstalledApp
import org.dr460nf1r3.dragoneye.core.update.ReleaseSource
import org.dr460nf1r3.dragoneye.core.update.UpdateCheck
import org.dr460nf1r3.dragoneye.core.update.UpdateDisplay
import org.dr460nf1r3.dragoneye.core.update.UpdateSettings
import java.time.Clock

@Module
@InstallIn(SingletonComponent::class)
internal interface UpdateModule {
    @Binds
    fun display(notification: UpdateNotification): UpdateDisplay

    companion object {
        @Provides
        fun check(
            source: ReleaseSource,
            settings: UpdateSettings,
            display: UpdateDisplay,
            installed: InstalledApp,
            clock: Clock,
        ): UpdateCheck =
            UpdateCheck(
                source = source,
                settings = settings,
                display = display,
                installed = installed.version,
                clock = clock,
            )
    }
}
