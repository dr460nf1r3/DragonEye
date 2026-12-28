package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** The panels above the first row of a dashboard are in a row without a title. */
@Serializable
public data class Row(
    val title: String?,
    val isCollapsed: Boolean,
    val repeat: String?,
    val panels: List<Panel>,
)
