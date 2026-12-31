package org.dr460nf1r3.dragoneye.core.device

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import org.dr460nf1r3.dragoneye.core.device.sealed.EncryptedKeptStore
import org.dr460nf1r3.dragoneye.core.device.sealed.EncryptedRecentStore
import org.dr460nf1r3.dragoneye.core.device.settings.FileOfflineStore
import org.dr460nf1r3.dragoneye.core.kept.KeptWriter
import org.dr460nf1r3.dragoneye.core.model.ProfileData

/** What the phone keeps of a profile to show it again without a network. */
@Module
@InstallIn(SingletonComponent::class)
internal interface OfflineDataModule {
    @Binds
    @IntoSet
    fun kept(store: EncryptedKeptStore): ProfileData

    @Binds
    @IntoSet
    fun keptWrites(writer: KeptWriter): ProfileData

    @Binds
    @IntoSet
    fun offline(store: FileOfflineStore): ProfileData

    @Binds
    @IntoSet
    fun recentDashboards(store: EncryptedRecentStore): ProfileData

    companion object {
        @Provides
        fun keptStore(files: DeviceFiles): EncryptedKeptStore = files.kept

        @Provides
        fun keptWriter(files: DeviceFiles): KeptWriter = files.keptWriter

        @Provides
        fun offlineStore(files: DeviceFiles): FileOfflineStore = files.offline

        @Provides
        fun recentStore(files: DeviceFiles): EncryptedRecentStore = files.recentDashboards
    }
}
