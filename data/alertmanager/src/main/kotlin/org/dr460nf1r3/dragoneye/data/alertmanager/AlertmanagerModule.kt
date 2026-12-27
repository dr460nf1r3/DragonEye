package org.dr460nf1r3.dragoneye.data.alertmanager

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import org.dr460nf1r3.dragoneye.core.alerts.AlertSource
import org.dr460nf1r3.dragoneye.core.alerts.ConfirmationGuard
import org.dr460nf1r3.dragoneye.core.alerts.RemoteControl
import org.dr460nf1r3.dragoneye.core.alerts.SilenceControl
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDrafts
import org.dr460nf1r3.dragoneye.core.alerts.SilenceListener
import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedHttp
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.model.AppLockSettings
import org.dr460nf1r3.dragoneye.core.model.DeviceUnlock
import java.time.Clock

@Module
@InstallIn(SingletonComponent::class)
internal object AlertmanagerModule {
    @Provides
    fun source(
        http: AuthenticatedHttp,
        threads: ParserThreads,
    ): AlertSource = ProxyAlertSource(http, threads)

    @Provides
    fun silences(
        http: AuthenticatedHttp,
        threads: ParserThreads,
        listener: SilenceListener,
    ): SilenceControl = AnnouncedSilenceControl(ProxySilenceControl(http, threads), listener)

    @Provides
    fun remoteControl(
        source: AlertSource,
        silences: SilenceControl,
        appLock: AppLockSettings,
        unlock: DeviceUnlock,
    ): RemoteControl = RemoteControl(source, silences, ConfirmationGuard(appLock, unlock))

    @Provides
    fun drafts(clock: Clock): SilenceDrafts = SilenceDrafts(clock)
}
