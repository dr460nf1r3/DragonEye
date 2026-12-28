package org.dr460nf1r3.dragoneye.core.diagram.nodegraph

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlacedText
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneText

internal const val NODE_NAME = 12f
private const val NAME_WIDTH = 140f
private const val NAME_GAP = 6f
private const val LINE_HEIGHT = 16f
private const val VALUE_SHARE = 1.75f
private const val ICON_SHARE = 0.6f

/** What the drawing of a node needs in each frame, in units of the plane. */
internal data class NodeLook(
    val drawn: DrawnNode,
) {
    private val node = drawn.node
    private val below = drawn.center + Offset(x = 0f, y = node.radius + NAME_GAP)
    val name = PlacedText(PlaneText(text = drawn.name, size = NODE_NAME, width = NAME_WIDTH), below)
    val subtitle =
        PlacedText(
            text = PlaneText(text = node.subtitle, size = NODE_NAME, width = NAME_WIDTH),
            at = below + Offset(x = 0f, y = LINE_HEIGHT),
        )
    val iconArea = Rect(drawn.center, node.radius * ICON_SHARE)

    /** An icon takes the place of the values. */
    val values: List<PlacedText> =
        listOf(node.main, node.secondary).filter { it.isNotEmpty() && drawn.icon == null }.run {
            mapIndexed { index, value ->
                PlacedText(
                    text = PlaneText(text = value, size = NODE_NAME, width = node.radius * VALUE_SHARE),
                    at = drawn.center + Offset(x = 0f, y = index * LINE_HEIGHT - size * LINE_HEIGHT / 2),
                )
            }
        }
}
