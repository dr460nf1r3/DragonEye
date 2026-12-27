package org.dr460nf1r3.dragoneye.core.device

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import org.dr460nf1r3.dragoneye.core.dashboard.SnapshotStore
import org.dr460nf1r3.dragoneye.core.model.AppLockSettings
import org.dr460nf1r3.dragoneye.core.model.AppearanceSettings
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.notify.NotificationStore
import org.dr460nf1r3.dragoneye.core.query.log.QueryLogStore

/** What the app stores in its [DeviceFiles]. */
@Module
@InstallIn(SingletonComponent::class)
internal object StoreModule {
    @Provides
    fun snapshots(files: DeviceFiles): SnapshotStore = files.snapshots

    @Provides
    fun profiles(files: DeviceFiles): ProfileStore = files.profiles

    @Provides
    fun appLock(files: DeviceFiles): AppLockSettings = files.appLock

    @Provides
    fun appearance(files: DeviceFiles): AppearanceSettings = files.appearance

    @Provides
    fun queryLogs(files: DeviceFiles): QueryLogStore = files.queryLogs

    @Provides
    fun notifications(files: DeviceFiles): NotificationStore = files.notifications
}
