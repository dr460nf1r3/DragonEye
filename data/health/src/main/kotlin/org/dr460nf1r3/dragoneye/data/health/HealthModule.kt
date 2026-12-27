package org.dr460nf1r3.dragoneye.data.health

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import org.dr460nf1r3.dragoneye.core.alerts.AlertSource
import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedHttp
import org.dr460nf1r3.dragoneye.core.auth.RelayHttp
import org.dr460nf1r3.dragoneye.core.health.PrometheusHealthSource
import org.dr460nf1r3.dragoneye.core.health.StackHealthSource

@Module
@InstallIn(SingletonComponent::class)
internal object HealthModule {
    @Provides
    fun source(
        http: AuthenticatedHttp,
        relay: RelayHttp,
        prometheus: PrometheusHealthSource,
        alerts: AlertSource,
    ): StackHealthSource =
        LiveStackHealth(
            grafana = GrafanaHealthSource(http),
            prometheus = prometheus,
            alerts = alerts,
            relay = RelayStatusSource(relay),
        )
}
