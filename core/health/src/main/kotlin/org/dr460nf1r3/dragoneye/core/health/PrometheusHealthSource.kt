package org.dr460nf1r3.dragoneye.core.health

import org.dr460nf1r3.dragoneye.core.model.Profile

/** What the Prometheus of a profile tells about itself and about Alertmanager. */
public interface PrometheusHealthSource {
    public suspend fun health(profile: Profile): PrometheusHealth

    public suspend fun alertmanager(profile: Profile): AlertmanagerMetrics
}
