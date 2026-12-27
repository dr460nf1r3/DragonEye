package org.dr460nf1r3.dragoneye.data.alertmanager

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import org.dr460nf1r3.dragoneye.core.alerts.AlertSource
import org.dr460nf1r3.dragoneye.core.alerts.RemoteControl
import org.dr460nf1r3.dragoneye.core.alerts.SilenceControl
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDrafts
import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedHttp
import java.time.Clock

@Module
@InstallIn(SingletonComponent::class)
internal object AlertmanagerModule {
    @Provides
    fun source(http: AuthenticatedHttp): AlertSource = ProxyAlertSource(http)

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
