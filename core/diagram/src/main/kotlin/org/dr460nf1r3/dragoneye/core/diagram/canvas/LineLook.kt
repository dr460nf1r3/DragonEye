package org.dr460nf1r3.dragoneye.core.diagram.canvas

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasConnection.Arrow
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasConnection.Style
import org.dr460nf1r3.dragoneye.core.diagram.plane.Strokes
import org.dr460nf1r3.dragoneye.core.diagram.plane.arrowOf
import org.dr460nf1r3.dragoneye.core.diagram.plane.cut
import org.dr460nf1r3.dragoneye.core.diagram.plane.pathOf

/** The length of an arrow for a line that is one unit wide. */
internal const val ARROW_LENGTH: Float = 10f
private const val ARROW_HALF = 0.35f
private const val OVERLAP = 0.9f
private const val DASH = 8f
private const val DOT = 3f

/** What the drawing of a [line] needs in each frame, in units of the plane. */
internal class LineLook(
    val line: DrawnLine,
) {
    val space: Rect = line.space

    val strokes: Strokes =
        Strokes(
            when (line.style) {
                Style.SOLID -> null
                Style.DASHED -> PathEffect.dashPathEffect(floatArrayOf(DASH, DASH))
                Style.DOTTED -> PathEffect.dashPathEffect(floatArrayOf(DOT, DOT))
            },
        )

    private var last = PathsOfWidth(line, line.width)

    /** A thin line becomes wider on the plane when the plane becomes smaller, so its paths change with the zoom. */
    fun pathsFor(width: Float): PathsOfWidth {
        if (width != last.width) last = PathsOfWidth(line, width)
        return last
    }

    /**
     * The line and its arrows, whose length comes from the [width]. Ported from
     * public/app/plugins/panel/canvas/components/connections/ConnectionSVG.tsx of Grafana 13.4.0 (AGPL-3.0-only).
     */
    class PathsOfWidth(
        line: DrawnLine,
        val width: Float,
    ) {
        private val length = width * ARROW_LENGTH
        private val points = line.points
        private val hasStart = line.arrow == Arrow.REVERSE || line.arrow == Arrow.BOTH
        private val hasEnd = line.arrow == Arrow.FORWARD || line.arrow == Arrow.BOTH

        val body: Path =
            pathOf(
                points.cut(start = if (hasStart) length * OVERLAP else 0f, end = if (hasEnd) length * OVERLAP else 0f),
            )
        val arrows: List<Path> =
            listOfNotNull(
                if (hasEnd) {
                    arrowOf(
                        tail = points.cut(start = 0f, end = length).ifEmpty { points }.last(),
                        tip = points.last(),
                        spread = ARROW_HALF,
                    )
                } else {
                    null
                },
                if (hasStart) {
                    arrowOf(
                        tail = points.cut(start = length, end = 0f).ifEmpty { points }.first(),
                        tip = points.first(),
                        spread = ARROW_HALF,
                    )
                } else {
                    null
                },
            )
    }
}
