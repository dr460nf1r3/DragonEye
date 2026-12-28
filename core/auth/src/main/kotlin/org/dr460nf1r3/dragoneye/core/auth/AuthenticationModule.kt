package org.dr460nf1r3.dragoneye.core.auth

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import org.dr460nf1r3.dragoneye.core.auth.http.Transport
import org.dr460nf1r3.dragoneye.core.auth.owner.GuardedProfile
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.OwnProfile
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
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
    fun authentication(
        storage: SealedStorage,
        trust: TransportTrust,
        localNetwork: LocalNetworkAccess,
        clock: Clock,
        logger: Logger,
    ): Authentication {
        val client = OkHttpClient.Builder().readTimeout(limitForSlowQuery).build()
        return Authentication(
            transport = Transport(client, trust, localNetwork),
            storage = storage,
            clock = clock,
            logger = logger,
        )
    }

    @Provides
    fun http(authentication: Authentication): AuthenticatedHttp = authentication.http

    @Provides
    fun relayHttp(authentication: Authentication): RelayHttp = authentication.relayHttp

    /** It has no scope, because each view model has its own. */
    @Provides
    fun ownProfile(
        profiles: ProfileStore,
        sessions: Sessions,
    ): OwnProfile = GuardedProfile(profiles, sessions)

    @Provides
    fun parserThreads(): ParserThreads = ParserThreads()
}
