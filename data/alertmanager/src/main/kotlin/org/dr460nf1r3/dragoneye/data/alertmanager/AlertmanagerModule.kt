package org.dr460nf1r3.dragoneye.data.alertmanager

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.Multibinds
import org.dr460nf1r3.dragoneye.core.alerts.AlertObserver
import org.dr460nf1r3.dragoneye.core.alerts.AlertSource
import org.dr460nf1r3.dragoneye.core.alerts.ConfirmationGuard
import org.dr460nf1r3.dragoneye.core.alerts.ObservedAlertSource
import org.dr460nf1r3.dragoneye.core.alerts.RemoteControl
import org.dr460nf1r3.dragoneye.core.alerts.SilenceChanges
import org.dr460nf1r3.dragoneye.core.alerts.SilenceControl
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDrafts
import org.dr460nf1r3.dragoneye.core.alerts.SilenceListener
import org.dr460nf1r3.dragoneye.core.alerts.kept.AlertKeeper
import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedHttp
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.kept.KeptWriter
import org.dr460nf1r3.dragoneye.core.model.AppLockSettings
import org.dr460nf1r3.dragoneye.core.model.DeviceUnlock
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal interface AlertmanagerModule {
    /** Another module adds an observer with `@IntoSet`. */
    @Multibinds
    fun observers(): Set<AlertObserver>

    companion object {
        @Provides
        fun source(
            http: AuthenticatedHttp,
            threads: ParserThreads,
            observers: Set<@JvmSuppressWildcards AlertObserver>,
            keeper: AlertKeeper,
        ): AlertSource = ObservedAlertSource(ProxyAlertSource(http, threads), observers + keeper)

        @Provides
        fun silences(
            http: AuthenticatedHttp,
            threads: ParserThreads,
            listener: SilenceListener,
            keeper: AlertKeeper,
        ): SilenceControl =
            AnnouncedSilenceControl(ProxySilenceControl(http, threads), listener, observers = setOf(keeper))

        @Provides
        fun keeper(
            writer: KeptWriter,
            clock: Clock,
        ): AlertKeeper = AlertKeeper(writer, clock)

        @Provides
        fun remoteControl(
            source: AlertSource,
            silences: SilenceControl,
            appLock: AppLockSettings,
            unlock: DeviceUnlock,
        ): RemoteControl = RemoteControl(source, silences, ConfirmationGuard(appLock, unlock))

        @Provides
        @Singleton
        fun changes(): SilenceChanges = SilenceChanges()

        @Provides
        fun drafts(clock: Clock): SilenceDrafts = SilenceDrafts(clock)
    }
}
