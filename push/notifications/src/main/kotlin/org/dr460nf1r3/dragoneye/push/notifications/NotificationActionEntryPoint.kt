package org.dr460nf1r3.dragoneye.push.notifications

import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface NotificationActionEntryPoint {
    fun runner(): ActionRunner

    fun posted(): PostedNotifications
}
