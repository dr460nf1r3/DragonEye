package org.dr460nf1r3.dragoneye.core.device

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import org.dr460nf1r3.dragoneye.core.device.sealed.EncryptedSnapshotStore
import org.dr460nf1r3.dragoneye.core.device.settings.FileNotificationStore
import org.dr460nf1r3.dragoneye.core.device.settings.FileQueryLogStore
import org.dr460nf1r3.dragoneye.core.model.AllProfileData
import org.dr460nf1r3.dragoneye.core.model.ProfileData
import javax.inject.Provider

@Module
@InstallIn(SingletonComponent::class)
internal interface ProfileDataModule {
    @Binds
    @IntoSet
    fun snapshots(store: EncryptedSnapshotStore): ProfileData

    @Binds
    @IntoSet
    fun queryLogs(store: FileQueryLogStore): ProfileData

    @Binds
    @IntoSet
    fun notifications(store: FileNotificationStore): ProfileData

    companion object {
        @Provides
        fun all(stores: Provider<Set<@JvmSuppressWildcards ProfileData>>): AllProfileData = AllProfileData(stores::get)

        @Provides
        fun snapshotStore(files: DeviceFiles): EncryptedSnapshotStore = files.snapshots

        @Provides
        fun queryLogStore(files: DeviceFiles): FileQueryLogStore = files.queryLogs

        @Provides
        fun notificationStore(files: DeviceFiles): FileNotificationStore = files.notifications
    }
}
