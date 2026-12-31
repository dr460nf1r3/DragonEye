package org.dr460nf1r3.dragoneye.core.device

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import org.dr460nf1r3.dragoneye.core.device.sealed.EncryptedChoiceStore
import org.dr460nf1r3.dragoneye.core.device.sealed.EncryptedKeptStore
import org.dr460nf1r3.dragoneye.core.device.sealed.EncryptedRecentStore
import org.dr460nf1r3.dragoneye.core.device.settings.FileNotificationStore
import org.dr460nf1r3.dragoneye.core.device.settings.FileOfflineStore
import org.dr460nf1r3.dragoneye.core.device.settings.FileProfileStore
import org.dr460nf1r3.dragoneye.core.device.settings.FileQueryLogStore
import org.dr460nf1r3.dragoneye.core.device.settings.FileSilenceTemplateStore
import org.dr460nf1r3.dragoneye.core.device.share.CachedShares
import org.dr460nf1r3.dragoneye.core.kept.KeptWriter

/** The files with the data of the profiles, for [ProfileDataModule]. */
@Module
@InstallIn(SingletonComponent::class)
internal object ProfileFileModule {
    @Provides
    fun profileEntries(files: DeviceFiles): FileProfileStore = files.savedProfiles

    @Provides
    fun keptStore(files: DeviceFiles): EncryptedKeptStore = files.kept

    @Provides
    fun keptWriter(files: DeviceFiles): KeptWriter = files.keptWriter

    @Provides
    fun queryLogStore(files: DeviceFiles): FileQueryLogStore = files.queryLogs

    @Provides
    fun templateStore(files: DeviceFiles): FileSilenceTemplateStore = files.templates

    @Provides
    fun choiceStore(files: DeviceFiles): EncryptedChoiceStore = files.choices

    @Provides
    fun recentStore(files: DeviceFiles): EncryptedRecentStore = files.recentDashboards

    @Provides
    fun offlineStore(files: DeviceFiles): FileOfflineStore = files.offline

    @Provides
    fun notificationStore(files: DeviceFiles): FileNotificationStore = files.notifications

    @Provides
    fun cachedShares(files: DeviceFiles): CachedShares = files.shares
}
