package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.health.AlertmanagerMetrics
import org.dr460nf1r3.dragoneye.core.health.ConfigurationReload
import org.dr460nf1r3.dragoneye.core.health.PrometheusHealth
import org.dr460nf1r3.dragoneye.core.health.PrometheusHealthSource
import org.dr460nf1r3.dragoneye.core.health.Reading
import org.dr460nf1r3.dragoneye.core.model.Profile
import java.time.Instant

/** A Prometheus and an Alertmanager without problems, until the test changes them. */
class FakePrometheusHealthSource : PrometheusHealthSource {
    private val configuration = ConfigurationReload(isSuccessful = true, loadedAt = Instant.EPOCH)
    private val runtime =
        PrometheusHealth.Runtime(
            startedAt = Instant.EPOCH,
            configuration = configuration,
            retention = "15d",
            corruptions = 0,
        )
    var health =
        PrometheusHealth(
            version = Reading.Known("3.16.0"),
            runtime = Reading.Known(runtime),
            storage = Reading.Known(PrometheusHealth.Storage(series = 1_000, bytes = 1_000_000)),
            targets = Reading.Known(PrometheusHealth.Share(failed = 0, total = 5)),
            rules = Reading.Known(PrometheusHealth.Share(failed = 0, total = 2)),
        )
    var alertmanager = AlertmanagerMetrics(Reading.Known(configuration), failures = Reading.Known(emptyList()))

    override suspend fun health(profile: Profile): PrometheusHealth = health

    override suspend fun alertmanager(profile: Profile): AlertmanagerMetrics = alertmanager
}
