package org.dr460nf1r3.dragoneye.feature.dashboards.open

import kotlinx.serialization.Serializable
import kotlin.time.Duration

/** A null [interval] turns the refresh off, also in a dashboard that has one. */
@Serializable
internal data class RefreshChoice(
    val interval: Duration?,
)
