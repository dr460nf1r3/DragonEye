package org.dr460nf1r3.dragoneye.push

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import org.dr460nf1r3.dragoneye.core.alerts.AlertSource
import org.dr460nf1r3.dragoneye.core.alerts.SilenceControl
import org.dr460nf1r3.dragoneye.core.auth.Authentication
import org.dr460nf1r3.dragoneye.core.auth.RelayTokens
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.auth.userName
import org.dr460nf1r3.dragoneye.core.dashboard.SnapshotStore
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.notify.AlertNotifier
import org.dr460nf1r3.dragoneye.core.notify.DeviceRegistry
import org.dr460nf1r3.dragoneye.core.notify.NotificationActions
import org.dr460nf1r3.dragoneye.core.notify.NotificationDisplay
import org.dr460nf1r3.dragoneye.core.notify.NotificationStore
import org.dr460nf1r3.dragoneye.core.notify.PushEvents
import org.dr460nf1r3.dragoneye.core.notify.PushInbox
import org.dr460nf1r3.dragoneye.core.notify.PushRegistrar
import org.dr460nf1r3.dragoneye.core.notify.PushTransport
import org.dr460nf1r3.dragoneye.core.notify.RefreshQueue
import org.dr460nf1r3.dragoneye.core.notify.SilenceNotifier
import org.dr460nf1r3.dragoneye.feature.notifications.PushSettingsListener
import org.dr460nf1r3.dragoneye.login.SessionsWithSnapshots
import java.time.Clock
import java.time.ZoneId
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal interface PushModule {
    @Binds
    fun settingsListener(sync: PushSync): PushSettingsListener

    companion object {
        @Provides
        @Singleton
        @AppScope
        fun scope(): CoroutineScope = scopeOfProcess()

        @Provides
        @Singleton
        fun notifier(
            source: AlertSource,
            store: NotificationStore,
            display: NotificationDisplay,
            clock: Clock,
        ): AlertNotifier =
            AlertNotifier(
                source = source,
                store = store,
                display = display,
                clock = clock,
                zone = ZoneId::systemDefault,
            )

        @Provides
        @Singleton
        fun silenceNotifier(
            silences: SilenceControl,
            store: NotificationStore,
            display: NotificationDisplay,
            queue: RefreshQueue,
            clock: Clock,
            sessions: Sessions,
        ): SilenceNotifier =
            SilenceNotifier(
                silences = silences,
                store = store,
                display = display,
                queue = queue,
                creator = sessions::userName,
                now = { clock.instant().atZone(ZoneId.systemDefault()) },
            )

        @Provides
        @Singleton
        fun registrar(
            profiles: ProfileStore,
            store: NotificationStore,
            registry: DeviceRegistry,
            transports: Set<@JvmSuppressWildcards PushTransport>,
        ): PushRegistrar =
            PushRegistrar(profiles = profiles, store = store, registry = registry, transports = transports)

        /** Each transport gets it, so it cannot have the transports. */
        @Provides
        @Singleton
        fun events(
            profiles: ProfileStore,
            store: NotificationStore,
            registry: DeviceRegistry,
            queue: RefreshQueue,
            clock: Clock,
            logger: Logger,
        ): PushEvents =
            PushInbox(
                profiles = profiles,
                store = store,
                registry = registry,
                queue = queue,
                clock = clock,
                logger = logger,
            )

        @Provides
        fun actions(
            source: AlertSource,
            silences: SilenceControl,
            clock: Clock,
            sessions: Sessions,
        ): NotificationActions =
            NotificationActions(source = source, silences = silences, clock = clock, creator = sessions::userName)

        @Provides
        fun sessions(
            authentication: Authentication,
            profiles: ProfileStore,
            snapshots: SnapshotStore,
            registrar: PushRegistrar,
            @AppScope scope: CoroutineScope,
        ): Sessions =
            SessionsWithSnapshots(
                sessions =
                    SessionsWithPush(
                        sessions = authentication.sessions,
                        profiles = profiles,
                        registrar = registrar,
                        scope = scope,
                    ),
                snapshots = snapshots,
            )

        @Provides
        fun relayTokens(
            authentication: Authentication,
            sync: PushSync,
        ): RelayTokens = RelayTokensWithPush(authentication.relayTokens, sync)
    }
}
