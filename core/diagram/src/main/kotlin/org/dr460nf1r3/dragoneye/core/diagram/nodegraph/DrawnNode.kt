package org.dr460nf1r3.dragoneye.core.diagram.nodegraph

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import org.dr460nf1r3.dragoneye.core.diagram.icon.SvgIcon
import kotlin.math.ceil

private const val RING_SHARE = 0.075f
private const val HALF_NAME = 70f
private const val NAME_HEIGHT = 45f
private const val ONE_LINE = 28f
private const val LETTER = 8f

/** Ported from public/app/plugins/panel/nodeGraph/Node.tsx of Grafana 13.4.0 (AGPL-3.0-only). */
internal val Graph.Node.ring: Float get() = ceil(radius * RING_SHARE)

internal data class DrawnNode(
    val node: Graph.Node,
    val center: Offset,
    val icon: SvgIcon?,
) {
    val id = "node:${node.id}"
    val name = node.title.ifEmpty { node.id }

    /** The texts below the node, as wide as they are at most. */
    val label: Rect =
        run {
            val letters = maxOf(a = name.length, b = node.subtitle.length)
            val half = (letters * LETTER / 2).coerceAtMost(HALF_NAME)
            val top = center.y + node.radius
            Rect(
                left = center.x - half,
                top = top,
                right = center.x + half,
                bottom = top + if (node.subtitle.isEmpty()) ONE_LINE else NAME_HEIGHT,
            )
        }

    /** The node with its name below it. */
    val space: Rect =
        run {
            val half = maxOf(a = node.radius + node.ring, b = HALF_NAME)
            Rect(
                left = center.x - half,
                top = center.y - node.radius - node.ring,
                right = center.x + half,
                bottom = center.y + node.radius + NAME_HEIGHT,
            )
        }
}
