package org.dr460nf1r3.dragoneye.push.notifications

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import org.dr460nf1r3.dragoneye.core.notify.NotificationDisplay

@Module
@InstallIn(SingletonComponent::class)
internal interface NotificationsModule {
    @Binds
    fun display(display: AndroidNotificationDisplay): NotificationDisplay
}
