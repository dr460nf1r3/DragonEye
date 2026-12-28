package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** The [elements] in the order in which they are drawn. The [frame] is behind them if it has a background. */
@Serializable
public data class CanvasContent(
    val elements: List<CanvasElement> = emptyList(),
    val frame: CanvasElement? = null,
) : PanelContent.Diagram
