package org.dr460nf1r3.dragoneye.core.diagram

import android.content.res.Resources
import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.chart.mark.MarkName
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.FlameGraphContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.GeomapContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.NodeGraphContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.TracesContent
import org.dr460nf1r3.dragoneye.core.diagram.canvas.canvasDiagram
import org.dr460nf1r3.dragoneye.core.diagram.flamegraph.FlameScene
import org.dr460nf1r3.dragoneye.core.diagram.flamegraph.flameGraphDiagram
import org.dr460nf1r3.dragoneye.core.diagram.geomap.geomapDiagram
import org.dr460nf1r3.dragoneye.core.diagram.nodegraph.nodeGraphDiagram
import org.dr460nf1r3.dragoneye.core.diagram.plane.DiagramScene
import org.dr460nf1r3.dragoneye.core.diagram.trace.TraceScene
import org.dr460nf1r3.dragoneye.core.diagram.trace.traceDiagram

@Immutable
internal sealed interface Diagram {
    /** The [description] stands for the picture in a dashboard. */
    sealed interface Picture : Diagram {
        val description: String
        val legend: List<MarkName> get() = emptyList()
        val notices: List<String> get() = emptyList()
    }

    data class Drawing(
        val scene: DiagramScene,
        override val description: String,
        override val legend: List<MarkName> = emptyList(),
        override val notices: List<String> = emptyList(),
    ) : Picture

    data class Flames(
        val scene: FlameScene,
        override val description: String,
    ) : Picture

    data class Spans(
        val scene: TraceScene,
        override val description: String,
    ) : Picture

    data class Message(
        val text: String,
    ) : Diagram
}

internal fun noData(words: Resources): Diagram.Message = Diagram.Message(words.getString(R.string.diagram_no_data))

/** Null for a type that has no drawing. */
internal suspend fun diagramOf(request: DiagramRequest): Diagram? =
    when (val content = request.input.panel.content) {
        is NodeGraphContent -> nodeGraphDiagram(request, content)
        is CanvasContent -> canvasDiagram(request, content)
        is GeomapContent -> geomapDiagram(request, content)
        is FlameGraphContent -> flameGraphDiagram(request, content)
        is TracesContent -> traceDiagram(request)
        is PanelContent -> null
    }
