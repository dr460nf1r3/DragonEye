package org.dr460nf1r3.dragoneye.core.diagram.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasFigure.Server.Kind
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlanePen
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlanePlace

private const val SIDE = 75f
private const val LINE = 4f
private const val LAMP = 3.2f
private const val LAMP_EDGE = 1.5f

/**
 * Draws a server in the square of 75 units that its lines are for. A bulb does not blink. The lines are ported from
 * public/app/features/canvas/elements/server/types/single.tsx,
 * public/app/features/canvas/elements/server/types/stack.tsx,
 * public/app/features/canvas/elements/server/types/database.tsx and
 * public/app/features/canvas/elements/server/types/terminal.tsx of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun DrawScope.drawServer(
    drawn: DrawnElement,
    kind: Kind,
    place: PlanePlace,
    pen: PlanePen,
) {
    val rect = drawn.rect.shownOn(place)
    val shape = shapeOf(kind)
    val color = pen.colors.text
    val style = Stroke(width = LINE, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val factor = rect.minDimension / SIDE
    withTransform({
        translate(left = rect.center.x - SIDE / 2 * factor, top = rect.center.y - SIDE / 2 * factor)
        scale(scaleX = factor, scaleY = factor, pivot = Offset.Zero)
    }) {
        shape.cases.forEach { case ->
            drawn.lamps.status?.let { drawPath(case, pen.colors.areaOf(it)) }
            drawPath(case, color, style = style)
        }
        shape.lines.forEach { drawPath(it, color, style = style) }
        shape.lamps.forEach { lamp ->
            drawCircle(pen.colors.surface, radius = LAMP + LAMP_EDGE, center = lamp)
            drawCircle(drawn.lamps.bulb?.let(pen.colors::markOf) ?: color, radius = LAMP, center = lamp)
        }
    }
}

private class ServerShape(
    cases: List<String>,
    lines: List<String>,
    val lamps: List<Offset>,
) {
    val cases: List<Path> = cases.map(::pathOf)
    val lines: List<Path> = lines.map(::pathOf)

    private fun pathOf(data: String) = PathParser().parsePathString(data).toPath()
}

private fun shapeOf(kind: Kind) =
    when (kind) {
        Kind.SINGLE -> SINGLE
        Kind.STACK -> STACK
        Kind.DATABASE -> DATABASE
        Kind.TERMINAL -> TERMINAL
    }

private val SINGLE by lazy {
    ServerShape(
        cases =
            listOf(
                "m3.2812 55.659 9.125-52.377h50.188l9.125 52.377",
                "m3.2812 56.328c0-2.5246 2.0379-4.5625 4.5625-4.5625h59.313c2.5245 0 4.5625 2.0379 4.5625 4.5625" +
                    "v10.828c0 2.5245-2.038 4.5625-4.5625 4.5625h-59.313c-2.5246 0-4.5625-2.038-4.5625-4.5625z",
            ),
        lines = listOf("m12.406 61.742h30.69", "m52.8 51.765v19.953"),
        lamps = listOf(Offset(x = 62.2f, y = 61.75f)),
    )
}

private val STACK by lazy {
    ServerShape(
        cases =
            listOf("m3.4834 21.768 8.0783-19.456h50.875l8.0784 19.456") + listOf(24.852, 42.031, 59.172).map(::unitAt),
        lines =
            listOf(
                "m11.562 28.797h31.111",
                "m52.508 20.227v17.143",
                "m11.562 63.117h31.111",
                "m52.508 54.547v17.143",
                "m11.562 45.977h31.111",
                "m52.508 37.406v17.143",
            ),
        lamps = listOf(28.86f, 45.92f, 63.2f).map { Offset(x = 62.02f, y = it) },
    )
}

private fun unitAt(top: Double) =
    "m2.3125 ${top}c0-2.5592 2.0658-4.625 4.625-4.625h60.125c2.5592 0 4.625 2.0658 4.625 4.625v7.8933" +
        "c0 2.5592-2.0658 4.625-4.625 4.625h-60.125c-2.5592 0-4.625-2.0658-4.625-4.625z"

private val DATABASE by lazy {
    ServerShape(
        cases =
            listOf(
                "m2.6953 37.5v20.883c0 7.6725 15.592 13.922 34.805 13.922s34.805-6.2493 34.805-13.922v-20.883",
                "m2.6953 16.617v20.883c0 7.7035 15.592 13.922 34.805 13.922s34.805-6.2184 34.805-13.922v-20.883",
                "m37.5 30.539c19.212 0 34.805-6.2185 34.805-13.922 0-7.7034-15.592-13.922-34.805-13.922" +
                    "s-34.805 6.2184-34.805 13.922c0 7.7035 15.592 13.922 34.805 13.922z",
            ),
        lines = emptyList(),
        lamps = listOf(Offset(x = 40.47f, y = 61.48f), Offset(x = 51.29f, y = 60.36f), Offset(x = 62.12f, y = 57.29f)),
    )
}

private val TERMINAL by lazy {
    ServerShape(
        cases =
            listOf(
                "m5.3125 9.6562c0-3.5621 2.8754-6.4375 6.4375-6.4375h51.5c3.5621 0 6.4375 2.8754 6.4375 6.4375v28.625" +
                    "c0 3.5621-2.8754 6.4375-6.4375 6.4375h-51.5c-3.5621 0-6.4375-2.8754-6.4375-6.4375z",
                "m2.8125 59.859c0-2.5592 2.0658-4.625 4.625-4.625h60.125c2.5592 0 4.625 2.0658 4.625 4.625v7.8933" +
                    "c0 2.5592-2.0658 4.625-4.625 4.625h-60.125c-2.5592 0-4.625-2.0658-4.625-4.625z",
            ),
        lines = listOf("m37.5 46.719v2.875", "m24.625 51.343h25.75", "m12.062 63.804h31.111", "m53.008 55.234v17.143"),
        lamps = listOf(Offset(x = 62.52f, y = 63.86f)),
    )
}
