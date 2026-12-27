package org.dr460nf1r3.dragoneye.link

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import org.dr460nf1r3.dragoneye.push.notifications.NotificationLinks
import org.dr460nf1r3.dragoneye.surface.SurfaceLinks
import org.dr460nf1r3.dragoneye.surface.setup.SetupGate

@Module
@InstallIn(SingletonComponent::class)
internal interface LinkModule {
    @Binds
    fun setupGate(gate: AppSetupGate): SetupGate

    @Binds
    fun notificationLinks(links: ActivityLinks): NotificationLinks

    @Binds
    fun surfaceLinks(links: ActivityLinks): SurfaceLinks
}
