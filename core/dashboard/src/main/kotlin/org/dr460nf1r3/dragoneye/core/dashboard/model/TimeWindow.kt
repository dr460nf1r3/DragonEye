package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.model.TimeRange

/** A period as Grafana writes it, for example `now-6h` to `now`. It moves with the clock. */
@Serializable
public data class TimeWindow(
    val from: String,
    val to: String,
)

/** The same period, which does not move with the clock. Grafana reads digits as milliseconds since 1970. */
public fun TimeRange.toWindow(): TimeWindow =
    TimeWindow(from = start.toEpochMilli().toString(), to = end.toEpochMilli().toString())
