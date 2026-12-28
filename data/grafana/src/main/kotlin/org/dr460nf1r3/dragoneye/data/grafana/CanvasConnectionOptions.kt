package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasConnection
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasConnection.Arrow
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasConnection.Direction
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasConnection.Point
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasConnection.Style
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dimension

private const val DIRECTION = "direction"
private val NO_CORNER = Dimension.Scale(fixed = 0f)
private val WIDTH = Dimension.Scale(fixed = 2f, min = 1f, max = 10f)
private val ARROWS = mapOf("none" to Arrow.NONE, "reverse" to Arrow.REVERSE, "both" to Arrow.BOTH)
private val STYLES = mapOf("dashed" to Style.DASHED, "dotted" to Style.DOTTED)

/**
 * Ported from public/app/plugins/panel/canvas/migrations.ts of Grafana 13.4.0 (AGPL-3.0-only): a direction or a colour
 * can also be a plain text.
 */
internal fun connectionOf(connection: JsonObject): CanvasConnection =
    CanvasConnection(
        from = connection.pointOf("source") ?: Point(x = 0f, y = 0f),
        to = connection.pointOf("target") ?: Point(x = 0f, y = 0f),
        target = connection.filledText("targetName"),
        color = connection.colorOf("color"),
        width = connection.scaleOf("size", WIDTH),
        radius = connection.scaleOf("radius", NO_CORNER),
        direction = directionOf(connection),
        style = STYLES[connection.group("lineStyle").text("style")] ?: Style.SOLID,
        corners = connection.groups("vertices").mapNotNull(::pointOf),
        firstFrom = connection.pointOf("sourceOriginal"),
        firstTo = connection.pointOf("targetOriginal"),
    )

private fun directionOf(connection: JsonObject): Direction {
    if (connection[DIRECTION] is JsonPrimitive) return Direction(ARROWS[connection.text(DIRECTION)] ?: Arrow.FORWARD)
    val direction = connection.group(DIRECTION)
    return Direction(
        fixed = ARROWS[direction.text("fixed")] ?: Arrow.FORWARD,
        field = if (direction.text("mode") == "field") direction.filledText("field") else null,
    )
}

private fun JsonObject.pointOf(name: String): Point? = pointOf(group(name))

private fun pointOf(point: JsonObject): Point? {
    val x = point.length("x")
    val y = point.length("y")
    return if (x == null || y == null) null else Point(x = x, y = y)
}
