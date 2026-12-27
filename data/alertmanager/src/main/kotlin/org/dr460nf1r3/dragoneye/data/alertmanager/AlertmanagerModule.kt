package org.dr460nf1r3.dragoneye.data.alertmanager

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.Multibinds
import org.dr460nf1r3.dragoneye.core.alerts.AlertObserver
import org.dr460nf1r3.dragoneye.core.alerts.AlertSource
import org.dr460nf1r3.dragoneye.core.alerts.ObservedAlertSource
import org.dr460nf1r3.dragoneye.core.alerts.RemoteControl
import org.dr460nf1r3.dragoneye.core.alerts.SilenceControl
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDrafts
import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedHttp
import java.time.Clock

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
            observers: Set<@JvmSuppressWildcards AlertObserver>,
        ): AlertSource = ObservedAlertSource(ProxyAlertSource(http), observers)

        @Provides
        fun silences(http: AuthenticatedHttp): SilenceControl = ProxySilenceControl(http)

        @Provides
        fun remoteControl(
            source: AlertSource,
            silences: SilenceControl,
        ): RemoteControl = RemoteControl(source, silences)

        @Provides
        fun drafts(clock: Clock): SilenceDrafts = SilenceDrafts(clock)
    }
}
