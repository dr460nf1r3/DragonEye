package org.dr460nf1r3.dragoneye.core.diagram

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.chart.mark.MarkName
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.GeomapContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.NodeGraphContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.diagram.canvas.canvasDiagram
import org.dr460nf1r3.dragoneye.core.diagram.geomap.geomapDiagram
import org.dr460nf1r3.dragoneye.core.diagram.nodegraph.nodeGraphDiagram
import org.dr460nf1r3.dragoneye.core.diagram.plane.DiagramScene

@Immutable
internal sealed interface Diagram {
    /** The [description] stands for the drawing in a dashboard. */
    data class Drawing(
        val scene: DiagramScene,
        val description: String,
        val legend: List<MarkName> = emptyList(),
        val notices: List<String> = emptyList(),
    ) : Diagram

    data class Message(
        val text: String,
    ) : Diagram
}

/** Null for a type that has no drawing. */
internal suspend fun diagramOf(request: DiagramRequest): Diagram? =
    when (val content = request.input.panel.content) {
        is NodeGraphContent -> nodeGraphDiagram(request, content)
        is CanvasContent -> canvasDiagram(request, content)
        is GeomapContent -> geomapDiagram(request, content)
        is PanelContent -> null
    }
