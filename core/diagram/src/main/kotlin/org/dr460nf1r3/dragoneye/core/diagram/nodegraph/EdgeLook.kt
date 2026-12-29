package org.dr460nf1r3.dragoneye.core.diagram.nodegraph

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlacedText
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneText
import org.dr460nf1r3.dragoneye.core.diagram.plane.Strokes
import org.dr460nf1r3.dragoneye.core.diagram.plane.arrowOf
import org.dr460nf1r3.dragoneye.core.diagram.plane.pathOf
import org.dr460nf1r3.dragoneye.core.diagram.plane.pointAt

private const val ARROW_HALF = 0.4f
private const val LABEL = 10f
private const val LABEL_WIDTH = 80f
private const val LABEL_LINE = 14f

/** What the drawing of an edge needs in each frame, in units of the plane. Null for an edge without a length. */
internal class EdgeLook private constructor(
    val drawn: DrawnEdge,
) {
    val line: Path = pathOf(drawn.line)
    val strokes: Strokes =
        Strokes(
            drawn.edge.dashes
                .takeIf { it.isNotEmpty() }
                ?.let { PathEffect.dashPathEffect(it.toFloatArray()) },
        )
    val arrow: Path =
        drawn.line.run {
            val way = last() - get(size - 2)
            val along = if (way == Offset.Zero) way else way / way.getDistance()
            arrowOf(tail = last(), tip = last() + along * drawn.arrow, spread = ARROW_HALF)
        }
    val label: PlacedText =
        run {
            val texts = listOf(drawn.edge.main, drawn.edge.secondary).filter { it.isNotEmpty() }
            PlacedText(
                text =
                    PlaneText(
                        text = texts.joinToString("\n"),
                        size = LABEL,
                        width = LABEL_WIDTH,
                        lines = texts.size.coerceAtLeast(1),
                    ),
                at = drawn.line.pointAt(share = 0.5f) - Offset(x = 0f, y = texts.size * LABEL_LINE / 2),
            )
        }

    companion object {
        fun lookOf(drawn: DrawnEdge): EdgeLook? = if (drawn.line.size < 2) null else EdgeLook(drawn)
    }
}
