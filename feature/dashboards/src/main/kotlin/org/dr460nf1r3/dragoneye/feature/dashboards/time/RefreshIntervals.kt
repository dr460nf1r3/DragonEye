package org.dr460nf1r3.dragoneye.feature.dashboards.time

import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * The choices for the refresh.
 *
 * Ported from packages/grafana-ui/src/components/RefreshPicker/RefreshPicker.tsx of Grafana 13.4.0 (Apache-2.0).
 */
internal val REFRESH_INTERVALS =
    listOf(5.seconds, 10.seconds, 30.seconds, 1.minutes, 5.minutes, 15.minutes, 30.minutes, 1.hours, 2.hours, 1.days)
