package org.dr460nf1r3.dragoneye.core.device

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import org.dr460nf1r3.dragoneye.core.auth.Authentication
import org.dr460nf1r3.dragoneye.core.auth.LocalNetworkAccess
import org.dr460nf1r3.dragoneye.core.auth.TransportTrust
import org.dr460nf1r3.dragoneye.core.auth.loginNames
import org.dr460nf1r3.dragoneye.core.device.network.AndroidLocalNetworkAccess
import org.dr460nf1r3.dragoneye.core.device.network.AndroidTransportTrust
import org.dr460nf1r3.dragoneye.core.device.sealed.KeystoreMasterKey
import org.dr460nf1r3.dragoneye.core.model.KeptContent
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.notify.ShownNotifications
import java.time.Clock
import javax.inject.Provider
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

    /** The [authentication] and the [notifications] are providers, because they store their state in these files. */
    @Provides
    @Singleton
    fun files(
        @ApplicationContext context: Context,
        logger: Logger,
        authentication: Provider<Authentication>,
        contents: Set<@JvmSuppressWildcards KeptContent>,
        notifications: Provider<ShownNotifications>,
    ): DeviceFiles =
        DeviceFiles(
            context = context,
            masterKey = KeystoreMasterKey,
            logger = logger,
            userOf = { authentication.get().sessions.loginNames(it) },
            contents = contents + KeptContent { profile, _ -> notifications.get().forget(profile) },
        )
}
