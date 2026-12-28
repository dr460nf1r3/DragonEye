package org.dr460nf1r3.dragoneye.core.device

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import org.dr460nf1r3.dragoneye.core.auth.SealedStorage
import org.dr460nf1r3.dragoneye.core.dashboard.ChoiceStore
import org.dr460nf1r3.dragoneye.core.dashboard.SnapshotStore
import org.dr460nf1r3.dragoneye.core.logs.LogSettingsStore
import org.dr460nf1r3.dragoneye.core.model.AppLockSettings
import org.dr460nf1r3.dragoneye.core.model.AppearanceSettings
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.notify.NotificationStore
import org.dr460nf1r3.dragoneye.core.query.log.QueryLogStore
import org.dr460nf1r3.dragoneye.core.surface.SurfaceStore
import org.dr460nf1r3.dragoneye.core.update.UpdateSettings

/** The files of the phone, each one as the contract of the module that needs it. */
@Module
@InstallIn(SingletonComponent::class)
internal object StoreModule {
    @Provides
    fun sealedStorage(files: DeviceFiles): SealedStorage = files.sealedStorage

    @Provides
    fun snapshots(files: DeviceFiles): SnapshotStore = files.snapshots

    @Provides
    fun choices(files: DeviceFiles): ChoiceStore = files.choices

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

    @Provides
    fun logSettings(files: DeviceFiles): LogSettingsStore = files.logSettings

    @Provides
    fun surfaces(files: DeviceFiles): SurfaceStore = files.surfaces

    @Provides
    fun updates(files: DeviceFiles): UpdateSettings = files.updates
}
