package org.dr460nf1r3.dragoneye.core.device

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import org.dr460nf1r3.dragoneye.core.auth.StorageKey
import org.dr460nf1r3.dragoneye.core.backup.JournalFile
import org.dr460nf1r3.dragoneye.core.backup.ProfileListStore
import org.dr460nf1r3.dragoneye.core.dashboard.ChoiceStore
import org.dr460nf1r3.dragoneye.core.kept.KeptStore
import org.dr460nf1r3.dragoneye.core.kept.OfflineStore
import org.dr460nf1r3.dragoneye.core.model.ProfileOwners
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.model.SharedFiles
import org.dr460nf1r3.dragoneye.core.notify.NotificationStore
import org.dr460nf1r3.dragoneye.core.query.log.QueryLogStore
import org.dr460nf1r3.dragoneye.core.surface.SurfaceStore

/** The files of the phone, each one as the contract of the module that needs it. */
@Module
@InstallIn(SingletonComponent::class)
internal object StoreModule {
    @Provides
    fun kept(files: DeviceFiles): KeptStore = files.kept

    @Provides
    fun storageKey(files: DeviceFiles): StorageKey = files.storageKey

    @Provides
    fun choices(files: DeviceFiles): ChoiceStore = files.choices

    @Provides
    fun profileList(files: DeviceFiles): ProfileListStore = files.profileList

    @Provides
    fun restoreJournal(files: DeviceFiles): JournalFile = files.restoreJournal

    @Provides
    fun profiles(files: DeviceFiles): ProfileStore = files.profiles

    @Provides
    fun owners(files: DeviceFiles): ProfileOwners = files.owners

    @Provides
    fun queryLogs(files: DeviceFiles): QueryLogStore = files.queryLogs

    @Provides
    fun notifications(files: DeviceFiles): NotificationStore = files.notifications

    @Provides
    fun offline(files: DeviceFiles): OfflineStore = files.offline

    @Provides
    fun shares(files: DeviceFiles): SharedFiles = files.shares

    @Provides
    fun surfaces(files: DeviceFiles): SurfaceStore = files.surfaces
}
