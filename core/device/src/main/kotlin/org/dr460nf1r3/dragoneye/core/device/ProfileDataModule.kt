package org.dr460nf1r3.dragoneye.core.device

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import org.dr460nf1r3.dragoneye.core.device.sealed.EncryptedChoiceStore
import org.dr460nf1r3.dragoneye.core.device.sealed.EncryptedKeptStore
import org.dr460nf1r3.dragoneye.core.device.settings.FileNotificationStore
import org.dr460nf1r3.dragoneye.core.device.settings.FileOfflineStore
import org.dr460nf1r3.dragoneye.core.device.settings.FileProfileStore
import org.dr460nf1r3.dragoneye.core.device.settings.FileQueryLogStore
import org.dr460nf1r3.dragoneye.core.device.settings.FileSilenceTemplateStore
import org.dr460nf1r3.dragoneye.core.kept.KeptWriter
import org.dr460nf1r3.dragoneye.core.model.AllProfileData
import org.dr460nf1r3.dragoneye.core.model.EndedLogins
import org.dr460nf1r3.dragoneye.core.model.PendingEnds
import org.dr460nf1r3.dragoneye.core.model.ProfileData
import javax.inject.Provider
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal interface ProfileDataModule {
    @Binds
    @IntoSet
    fun entries(store: FileProfileStore): ProfileData

    @Binds
    @IntoSet
    fun queryLogs(store: FileQueryLogStore): ProfileData

    @Binds
    @IntoSet
    fun templates(store: FileSilenceTemplateStore): ProfileData

    @Binds
    @IntoSet
    fun choices(store: EncryptedChoiceStore): ProfileData

    @Binds
    @IntoSet
    fun notifications(store: FileNotificationStore): ProfileData

    @Binds
    @IntoSet
    fun kept(store: EncryptedKeptStore): ProfileData

    @Binds
    @IntoSet
    fun keptWrites(writer: KeptWriter): ProfileData

    @Binds
    @IntoSet
    fun offline(store: FileOfflineStore): ProfileData

    companion object {
        /** The files need it for a change of a profile, and it needs the record of the files. */
        @Provides
        @Singleton
        fun all(
            pending: Provider<PendingEnds>,
            stores: Provider<Set<@JvmSuppressWildcards ProfileData>>,
        ): AllProfileData = AllProfileData(pending::get, stores::get)

        @Provides
        fun pendingEnds(files: DeviceFiles): PendingEnds = files.pendingEnds

        @Provides
        fun endedLogins(files: DeviceFiles): EndedLogins = files.pendingEnds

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
        fun offlineStore(files: DeviceFiles): FileOfflineStore = files.offline

        @Provides
        fun notificationStore(files: DeviceFiles): FileNotificationStore = files.notifications
    }
}
