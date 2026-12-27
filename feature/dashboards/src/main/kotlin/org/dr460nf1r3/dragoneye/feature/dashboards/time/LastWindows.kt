package org.dr460nf1r3.dragoneye.feature.dashboards.time

import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow

internal const val NOW = "now"

/** Ported from packages/grafana-ui/src/components/DateTimePickers/options.ts of Grafana 13.4.0 (Apache-2.0). */
internal val LAST_WINDOWS: List<TimeWindow> =
    listOf("5m", "15m", "30m", "1h", "3h", "6h", "12h", "24h", "2d", "7d", "30d", "90d", "6M", "1y", "2y", "5y")
        .map { TimeWindow(from = "$NOW-$it", to = NOW) }
