package org.dr460nf1r3.dragoneye.data.relay

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import org.dr460nf1r3.dragoneye.core.alerts.AlertHistory
import org.dr460nf1r3.dragoneye.core.auth.RelayHttp

@Module
@InstallIn(SingletonComponent::class)
internal object RelayModule {
    @Provides
    fun history(http: RelayHttp): AlertHistory = RelayAlertHistory(http)
}
