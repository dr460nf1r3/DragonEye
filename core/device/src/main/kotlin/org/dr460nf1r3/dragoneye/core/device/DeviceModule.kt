package org.dr460nf1r3.dragoneye.core.device

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import org.dr460nf1r3.dragoneye.core.auth.LocalNetworkAccess
import org.dr460nf1r3.dragoneye.core.auth.SealedStorage
import org.dr460nf1r3.dragoneye.core.auth.TransportTrust
import org.dr460nf1r3.dragoneye.core.dashboard.SnapshotStore
import org.dr460nf1r3.dragoneye.core.device.network.AndroidLocalNetworkAccess
import org.dr460nf1r3.dragoneye.core.device.network.AndroidTransportTrust
import org.dr460nf1r3.dragoneye.core.device.sealed.KeystoreMasterKey
import org.dr460nf1r3.dragoneye.core.model.AppLockSettings
import org.dr460nf1r3.dragoneye.core.model.AppearanceSettings
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.notify.NotificationStore
import org.dr460nf1r3.dragoneye.core.query.log.QueryLogStore
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object DeviceModule {
    /** Only for the current moment. The zone of the phone can change, so a screen asks for it when it shows a time. */
    @Provides
    fun clock(): Clock = Clock.systemUTC()

    @Provides
    fun logger(): Logger = AndroidLogger

    @Provides
    fun transportTrust(): TransportTrust = AndroidTransportTrust()

    @Provides
    fun localNetworkAccess(
        @ApplicationContext context: Context,
    ): LocalNetworkAccess = AndroidLocalNetworkAccess(context)

    @Provides
    @Singleton
    fun files(
        @ApplicationContext context: Context,
        logger: Logger,
    ): DeviceFiles = DeviceFiles(context, KeystoreMasterKey, logger)

    @Provides
    fun sealedStorage(files: DeviceFiles): SealedStorage = files.sealedStorage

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
