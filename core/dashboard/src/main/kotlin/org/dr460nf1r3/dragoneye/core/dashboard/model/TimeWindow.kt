package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** A period as Grafana writes it, for example `now-6h` to `now`. It moves with the clock. */
@Serializable
public data class TimeWindow(
    val from: String,
    val to: String,
)
