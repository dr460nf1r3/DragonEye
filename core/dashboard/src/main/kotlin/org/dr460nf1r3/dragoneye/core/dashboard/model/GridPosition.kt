package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** The place in the grid of Grafana, which has 24 columns. */
@Serializable
public data class GridPosition(
    val x: Int,
    val y: Int,
    val width: Int,
    val height: Int,
)
