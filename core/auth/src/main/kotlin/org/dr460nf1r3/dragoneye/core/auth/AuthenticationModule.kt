package org.dr460nf1r3.dragoneye.core.auth

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import org.dr460nf1r3.dragoneye.core.auth.http.Transport
import org.dr460nf1r3.dragoneye.core.model.DeviceNetwork
import org.dr460nf1r3.dragoneye.core.model.EndedLogins
import org.dr460nf1r3.dragoneye.core.model.Logger
import java.time.Clock
import java.time.Duration
import javax.inject.Singleton

/** `app` provides [Sessions] and [RelayTokens], because a change of them also changes the push. */
@Module
@InstallIn(SingletonComponent::class)
internal object AuthenticationModule {
    private val limitForSlowQuery = Duration.ofSeconds(30)

    @Provides
    @Singleton
    fun transport(
        trust: TransportTrust,
        localNetwork: LocalNetworkAccess,
        network: DeviceNetwork,
    ): Transport {
        val client = OkHttpClient.Builder().readTimeout(limitForSlowQuery).build()
        return Transport(client = client, trust = trust, localNetwork = localNetwork, network = network)
    }

    @Provides
    @Singleton
    fun authentication(
        transport: Transport,
        storage: SealedStorage,
        endedLogins: EndedLogins,
        clock: Clock,
        logger: Logger,
    ): Authentication =
        Authentication(
            transport = transport,
            storage = storage,
            endedLogins = endedLogins,
            clock = clock,
            logger = logger,
        )

    @Provides
    fun http(authentication: Authentication): AuthenticatedHttp = authentication.http

    @Provides
    fun stream(authentication: Authentication): AuthenticatedStream = authentication.stream

    @Provides
    fun relayHttp(authentication: Authentication): RelayHttp = authentication.relayHttp

    @Provides
    fun parserThreads(): ParserThreads = ParserThreads()
}
