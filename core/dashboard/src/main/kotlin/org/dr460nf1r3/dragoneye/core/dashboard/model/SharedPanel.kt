package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** The panel with this [id] in Grafana, whose queries and maybe also its transformations give the result. */
@Serializable
public data class SharedPanel(
    val id: String,
    val hasTransformations: Boolean,
)

/** The data source of a target that uses the result of another panel of the same dashboard. */
public const val SHARED_PANEL_SOURCE: String = "-- Dashboard --"
