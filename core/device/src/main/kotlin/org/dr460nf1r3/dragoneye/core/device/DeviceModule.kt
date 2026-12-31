package org.dr460nf1r3.dragoneye.core.device

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import org.dr460nf1r3.dragoneye.core.assistant.connection.ModelTrust
import org.dr460nf1r3.dragoneye.core.auth.Authentication
import org.dr460nf1r3.dragoneye.core.auth.LocalNetworkAccess
import org.dr460nf1r3.dragoneye.core.auth.SealedStorage
import org.dr460nf1r3.dragoneye.core.auth.TransportTrust
import org.dr460nf1r3.dragoneye.core.auth.loginNames
import org.dr460nf1r3.dragoneye.core.device.network.AndroidDeviceNetwork
import org.dr460nf1r3.dragoneye.core.device.network.AndroidLocalNetworkAccess
import org.dr460nf1r3.dragoneye.core.device.network.AndroidTransportTrust
import org.dr460nf1r3.dragoneye.core.device.sealed.KeystoreMasterKey
import org.dr460nf1r3.dragoneye.core.kept.FeedConditions
import org.dr460nf1r3.dragoneye.core.model.AllProfileData
import org.dr460nf1r3.dragoneye.core.model.DeviceNetwork
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.ProfileOwners
import java.time.Clock
import javax.inject.Provider
import javax.inject.Singleton
import kotlin.time.TimeSource

@Module
@InstallIn(SingletonComponent::class)
internal object DeviceModule {
    /** Only for the current moment. The zone of the phone can change, so a screen asks for it when it shows a time. */
    @Provides
    fun clock(): Clock = Clock.systemUTC()

    @Provides
    fun elapsed(): TimeSource = ElapsedTime

    @Provides
    fun logger(): Logger = AndroidLogger

    @Provides
    fun transportTrust(): TransportTrust = AndroidTransportTrust()

    @Provides
    fun modelTrust(): ModelTrust = AndroidTransportTrust()

    @Provides
    fun localNetworkAccess(
        @ApplicationContext context: Context,
    ): LocalNetworkAccess = AndroidLocalNetworkAccess(context)

    @Provides
    @Singleton
    fun deviceNetwork(
        @ApplicationContext context: Context,
    ): DeviceNetwork = AndroidDeviceNetwork(context, CoroutineScope(SupervisorJob()))

    @Provides
    fun feedConditions(
        network: DeviceNetwork,
        owners: ProfileOwners,
        clock: Clock,
    ): FeedConditions = FeedConditions(network, owners, clock)

    @Provides
    fun sealedStorage(files: DeviceFiles): SealedStorage = files.sealedStorage

    /** The [authentication] is a provider, because it stores the logins in these files. */
    @Provides
    @Singleton
    fun files(
        @ApplicationContext context: Context,
        logger: Logger,
        clock: Clock,
        authentication: Provider<Authentication>,
        data: AllProfileData,
    ): DeviceFiles =
        DeviceFiles(
            context = context,
            masterKey = KeystoreMasterKey,
            logger = logger,
            clock = clock,
            life = ProfileLife(userOf = { authentication.get().sessions.loginNames(it) }, data = data),
        )
}
