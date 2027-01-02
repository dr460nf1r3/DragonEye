package org.dr460nf1r3.dragoneye.push

import dagger.Binds
import dagger.Lazy
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import kotlinx.coroutines.CoroutineScope
import org.dr460nf1r3.dragoneye.core.alerts.AlertSource
import org.dr460nf1r3.dragoneye.core.alerts.RelayAccountSource
import org.dr460nf1r3.dragoneye.core.alerts.SilenceControl
import org.dr460nf1r3.dragoneye.core.auth.Authentication
import org.dr460nf1r3.dragoneye.core.auth.RelayTokens
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.auth.loginName
import org.dr460nf1r3.dragoneye.core.auth.userName
import org.dr460nf1r3.dragoneye.core.model.AllProfileData
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileData
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileLogins
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.model.then
import org.dr460nf1r3.dragoneye.core.notify.AlertNotifier
import org.dr460nf1r3.dragoneye.core.notify.DeviceRegistry
import org.dr460nf1r3.dragoneye.core.notify.InvestigationStore
import org.dr460nf1r3.dragoneye.core.notify.NewAlertListener
import org.dr460nf1r3.dragoneye.core.notify.NotificationActions
import org.dr460nf1r3.dragoneye.core.notify.NotificationDisplay
import org.dr460nf1r3.dragoneye.core.notify.NotificationStore
import org.dr460nf1r3.dragoneye.core.notify.PushEvents
import org.dr460nf1r3.dragoneye.core.notify.PushInbox
import org.dr460nf1r3.dragoneye.core.notify.PushRegistrar
import org.dr460nf1r3.dragoneye.core.notify.PushTransport
import org.dr460nf1r3.dragoneye.core.notify.RefreshQueue
import org.dr460nf1r3.dragoneye.core.notify.ShownNotifications
import org.dr460nf1r3.dragoneye.core.notify.SilenceNotifier
import org.dr460nf1r3.dragoneye.feature.notifications.PushSettingsListener
import java.time.Clock
import java.time.ZoneId
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal interface PushModule {
    @Binds
    fun settingsListener(sync: PushSync): PushSettingsListener

    @Binds
    @IntoSet
    fun notificationData(shown: ShownNotifications): ProfileData

    companion object {
        @Provides
        @Singleton
        @AppScope
        fun scope(): CoroutineScope = scopeOfProcess()

        /** Not from the [Sessions] of the app, because their sign-out changes the notifications. */
        @Provides
        @Singleton
        fun shownNotifications(
            store: NotificationStore,
            display: NotificationDisplay,
            profiles: ProfileStore,
            authentication: Authentication,
        ): ShownNotifications =
            ShownNotifications(
                store = store,
                display = display,
                profiles = profiles,
                isSignedIn = { authentication.sessions.loginName(it) != null },
            )

        @Provides
        @Singleton
        fun notifier(
            source: AlertSource,
            shown: ShownNotifications,
            clock: Clock,
            investigations: InvestigationStore,
            listener: NewAlertListener,
        ): AlertNotifier =
            AlertNotifier(
                source = source,
                shown = shown,
                clock = clock,
                investigations = investigations,
                listener = listener,
                zone = ZoneId::systemDefault,
            )

        @Provides
        @Singleton
        fun silenceNotifier(
            silences: SilenceControl,
            shown: ShownNotifications,
            queue: RefreshQueue,
            clock: Clock,
            sessions: Sessions,
        ): SilenceNotifier =
            SilenceNotifier(
                silences = silences,
                shown = shown,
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
            accounts: RelayAccountSource,
            transports: Set<@JvmSuppressWildcards PushTransport>,
        ): PushRegistrar =
            PushRegistrar(
                profiles = profiles,
                store = store,
                registry = registry,
                accounts = accounts,
                transports = transports,
            )

        @Provides
        fun exit(
            registrar: PushRegistrar,
            @AppScope scope: CoroutineScope,
        ): RelayExit = RelayExit(registrar, scope)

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

        /** Not from the [sessions], because their sign-out changes the surfaces. */
        @Provides
        fun profileLogins(authentication: Authentication): ProfileLogins =
            ProfileLogins { profile ->
                authentication.sessions.userName(profile).then { Outcome.Success(Unit) }
            }

        /** The [sync] needs these sessions, so it comes later. */
        @Provides
        fun sessions(
            authentication: Authentication,
            profiles: ProfileStore,
            data: AllProfileData,
            exit: RelayExit,
            sync: Lazy<PushSync>,
        ): Sessions =
            SessionsWithPush(
                sessions =
                    authentication.sessions { profile, removal ->
                        data.end(profile, ProfileEnd.SIGNED_OUT, removal)
                    },
                profiles = profiles,
                exit = exit,
                renew = { sync.get().onChanged() },
            )

        @Provides
        fun relayTokens(
            authentication: Authentication,
            exit: RelayExit,
            sync: PushSync,
        ): RelayTokens = RelayTokensWithPush(tokens = authentication.relayTokens, exit = exit, sync = sync)
    }
}
