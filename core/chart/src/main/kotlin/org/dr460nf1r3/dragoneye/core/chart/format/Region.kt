package org.dr460nf1r3.dragoneye.core.chart.format

import java.time.Clock
import java.time.ZoneId
import java.util.Locale

/** The language of the phone, and the time zone of the dashboard. */
internal data class Region(
    val locale: Locale,
    val zone: ZoneId,
    val clock: Clock = Clock.systemUTC(),
)
