package org.dr460nf1r3.dragoneye.data.relay

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import org.dr460nf1r3.dragoneye.core.alerts.AlertHistory
import org.dr460nf1r3.dragoneye.core.alerts.RelayAccountSource
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.auth.RelayHttp
import org.dr460nf1r3.dragoneye.core.health.RelayStatusSource
import org.dr460nf1r3.dragoneye.core.notify.DeviceRegistry

@Module
@InstallIn(SingletonComponent::class)
internal object RelayModule {
    @Provides
    fun history(
        http: RelayHttp,
        threads: ParserThreads,
    ): AlertHistory = RelayAlertHistory(http, threads)

    @Provides
    fun devices(http: RelayHttp): DeviceRegistry = RelayDeviceRegistry(http)

    @Provides
    fun account(http: RelayHttp): RelayAccountSource = HttpRelayAccountSource(http)

    @Provides
    fun status(http: RelayHttp): RelayStatusSource = HttpRelayStatusSource(http)
}
