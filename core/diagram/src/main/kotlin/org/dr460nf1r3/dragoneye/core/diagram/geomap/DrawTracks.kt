package org.dr460nf1r3.dragoneye.core.diagram.geomap

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasConnection.Arrow
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlanePen
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlanePlace
import org.dr460nf1r3.dragoneye.core.diagram.plane.arrowOf
import kotlin.math.atan2

private const val SPREAD = 0.58f
private val SHORTEST = 2.dp
private val ARROW = arrowOf(tail = Offset.Zero, tip = Offset(x = 1f, y = 0f), spread = SPREAD)

/**
 * Pieces that are too short to see become one with the next piece. Ported from
 * public/app/plugins/panel/geomap/layers/data/routeLayer.tsx of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun DrawScope.drawTracks(
    tracks: List<MapTrack>,
    place: PlanePlace,
    pen: PlanePen,
) {
    val visible = place.visible
    tracks.forEach { track ->
        if (track.isIn(visible)) {
            track.forEachPiece(place, SHORTEST.toPx()) { from, to ->
                if (isPieceIn(visible, one = from.at, other = to.at)) {
                    drawPiece(track = track, from = from, to = to, place = place, pen = pen)
                }
            }
        }
    }
    val labels = MapLabels(pen)
    tracks.forEach { track ->
        if (track.isIn(visible)) {
            val middle = track.stops.run { first().at + last().at } / 2f
            with(labels) { write(track.text, track.label, at = place.toScreen(middle)) }
        }
    }
}

private fun MapTrack.isIn(visible: Rect) = isPieceIn(visible, one = bounds.topLeft, other = bounds.bottomRight)

private fun isPieceIn(
    visible: Rect,
    one: Offset,
    other: Offset,
) = minOf(a = one.x, b = other.x) - 1 < visible.right &&
    maxOf(a = one.x, b = other.x) + 1 > visible.left &&
    minOf(a = one.y, b = other.y) - 1 < visible.bottom &&
    maxOf(a = one.y, b = other.y) + 1 > visible.top

/** Calls [draw] for each two stops that are at least the [least] distance apart. A single place is its own piece. */
internal inline fun MapTrack.forEachPiece(
    place: PlanePlace,
    least: Float,
    draw: (from: MapTrack.Stop, to: MapTrack.Stop) -> Unit,
) {
    var before = stops.first()
    var isPoint = true
    stops.forEach { stop ->
        if ((stop.at - before.at).getDistance() * place.view.scale >= least) {
            draw(before, stop)
            before = stop
            isPoint = false
        }
    }
    if (isPoint) draw(before, before)
}

private fun DrawScope.drawPiece(
    track: MapTrack,
    from: MapTrack.Stop,
    to: MapTrack.Stop,
    place: PlanePlace,
    pen: PlanePen,
) {
    val first = from.shown(pen)
    val last = to.shown(pen)
    if (from === to) {
        drawCircle(first, radius = from.width.dp.toPx() / 2, center = place.toScreen(from.at))
        return
    }
    val way = place.toScreen(to.at) - place.toScreen(from.at)
    if ((from.gap + to.gap).dp.toPx() >= way.getDistance()) return
    val along = way / way.getDistance()
    val start = place.toScreen(from.at) + along * from.gap.dp.toPx()
    val end = place.toScreen(to.at) - along * to.gap.dp.toPx()
    val hasEnd = track.arrow == Arrow.FORWARD || track.arrow == Arrow.BOTH
    val hasStart = track.arrow == Arrow.REVERSE || track.arrow == Arrow.BOTH
    val endArrow = if (hasEnd) along * arrowOf(to, track, end - start) else Offset.Zero
    val startArrow = if (hasStart) along * arrowOf(from, track, end - start) else Offset.Zero
    drawBlend(
        blend = pen.blendOf(first = first, last = last),
        start = start + startArrow,
        end = end - endArrow,
        width = ((from.width + to.width) / 2).dp.toPx(),
        cap = if (track.arrow == Arrow.NONE) StrokeCap.Round else StrokeCap.Butt,
    )
    if (hasEnd) drawArrow(tail = end - endArrow, tip = end, color = last)
    if (hasStart) drawArrow(tail = start + startArrow, tip = start, color = first)
}

// The colours go from 0 to 1 on the horizontal axis, so one brush is enough for all pieces with the same colours.
private fun DrawScope.drawBlend(
    blend: Brush,
    start: Offset,
    end: Offset,
    width: Float,
    cap: StrokeCap,
) {
    val stroke = width / (end - start).getDistance()
    alongWay(start = start, end = end) {
        drawLine(
            brush = blend,
            start = Offset.Zero,
            end = Offset(x = 1f, y = 0f),
            strokeWidth = stroke,
            cap = cap,
        )
    }
}

private fun DrawScope.drawArrow(
    tail: Offset,
    tip: Offset,
    color: Color,
) {
    alongWay(start = tail, end = tip) { drawPath(ARROW, color) }
}

// The way becomes the horizontal axis from 0 to 1.
private inline fun DrawScope.alongWay(
    start: Offset,
    end: Offset,
    draw: DrawScope.() -> Unit,
) {
    val way = end - start
    val length = way.getDistance()
    if (length <= 0) return
    withTransform({
        translate(left = start.x, top = start.y)
        rotate(degrees = Math.toDegrees(atan2(y = way.y, x = way.x).toDouble()).toFloat(), pivot = Offset.Zero)
        scale(scaleX = length, scaleY = length, pivot = Offset.Zero)
    }) { draw() }
}

private fun DrawScope.arrowOf(
    stop: MapTrack.Stop,
    track: MapTrack,
    way: Offset,
): Float = (stop.width.dp.toPx() * track.arrowLength).coerceAtMost(way.getDistance() / 2)

private fun MapTrack.Stop.shown(pen: PlanePen): Color = color?.let(pen::markOf) ?: Color.Transparent
