package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** With [isGraphOnly], the dashboard asks for the graph without the list of the functions. */
@Serializable
public data class FlameGraphContent(
    val isGraphOnly: Boolean = false,
) : PanelContent.Diagram
