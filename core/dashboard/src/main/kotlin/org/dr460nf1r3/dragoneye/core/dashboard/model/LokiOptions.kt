package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** What only a query for Loki has. */
@Serializable
public data class LokiOptions(
    /** The most log lines in the answer. */
    val maxLines: Int,
)
