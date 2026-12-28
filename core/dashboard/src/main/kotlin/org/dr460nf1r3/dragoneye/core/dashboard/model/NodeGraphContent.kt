package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** The units and the colours of the arcs win over the ones of the fields. */
@Serializable
public data class NodeGraphContent(
    val layout: Layout = Layout.LAYERED,
    val nodes: Units = Units(),
    val edges: Units = Units(),
    /** The colour of each arc by the name of its field. */
    val arcColors: Map<String, String> = emptyMap(),
) : PanelContent.Diagram {
    public enum class Layout { LAYERED, FORCE, GRID }

    /** Of the first and the second value of a node or an edge. */
    @Serializable
    public data class Units(
        val main: String? = null,
        val secondary: String? = null,
    )
}
