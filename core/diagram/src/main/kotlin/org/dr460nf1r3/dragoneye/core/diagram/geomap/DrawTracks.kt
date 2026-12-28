package org.dr460nf1r3.dragoneye.core.diagram.geomap

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasConnection.Arrow
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlanePen
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlanePlace
import org.dr460nf1r3.dragoneye.core.diagram.plane.boundsOf
import org.dr460nf1r3.dragoneye.core.diagram.plane.drawArrow

private const val SPREAD = 0.58f
private val SHORTEST = 2.dp

/**
 * Pieces that are too short to see become one with the next piece. Ported from
 * public/app/plugins/panel/geomap/layers/data/routeLayer.tsx of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun DrawScope.drawTracks(
    tracks: List<MapTrack>,
    place: PlanePlace,
    pen: PlanePen,
) {
    val labels = MapLabels(pen)
    val shown = tracks.filter { it.bounds.inflate(1f).overlaps(place.visible) }
    shown.forEach { track ->
        val stops = track.longEnough(place, SHORTEST.toPx())
        stops.zipWithNext().forEach { (from, to) ->
            if (boundsOf(listOf(from.at, to.at)).inflate(1f).overlaps(place.visible)) {
                drawPiece(track.copy(stops = listOf(from, to)), place, pen)
            }
        }
        stops.singleOrNull()?.let { stop ->
            drawCircle(stop.shown(pen), radius = stop.width.dp.toPx() / 2, center = place.toScreen(stop.at))
        }
    }
    shown.filter { it.label != null }.forEach { track ->
        val middle = track.stops.run { first().at + last().at } / 2f
        with(labels) { write(track.text, track.label, at = place.toScreen(middle)) }
    }
}

/** The stops that are at least the [least] distance from the one before. */
internal fun MapTrack.longEnough(
    place: PlanePlace,
    least: Float,
): List<MapTrack.Stop> =
    buildList {
        stops.forEach { stop ->
            val before = lastOrNull()
            val way = if (before == null) least else (stop.at - before.at).getDistance() * place.view.scale
            if (way >= least) add(stop)
        }
    }

private fun DrawScope.drawPiece(
    piece: MapTrack,
    place: PlanePlace,
    pen: PlanePen,
) {
    val from = piece.stops.first()
    val to = piece.stops.last()
    val way = place.toScreen(to.at) - place.toScreen(from.at)
    if ((from.gap + to.gap).dp.toPx() >= way.getDistance()) return
    val along = way / way.getDistance()
    val start = place.toScreen(from.at) + along * from.gap.dp.toPx()
    val end = place.toScreen(to.at) - along * to.gap.dp.toPx()
    val colors = listOf(from.shown(pen), to.shown(pen))
    val hasEnd = piece.arrow == Arrow.FORWARD || piece.arrow == Arrow.BOTH
    val hasStart = piece.arrow == Arrow.REVERSE || piece.arrow == Arrow.BOTH
    val endArrow = if (hasEnd) along * arrowOf(to, piece, end - start) else Offset.Zero
    val startArrow = if (hasStart) along * arrowOf(from, piece, end - start) else Offset.Zero
    drawLine(
        brush = Brush.linearGradient(colors, start = start, end = end),
        start = start + startArrow,
        end = end - endArrow,
        strokeWidth = ((from.width + to.width) / 2).dp.toPx(),
        cap = if (piece.arrow == Arrow.NONE) StrokeCap.Round else StrokeCap.Butt,
    )
    if (hasEnd) drawArrow(tail = end - endArrow, tip = end, spread = SPREAD, color = colors.last())
    if (hasStart) drawArrow(tail = start + startArrow, tip = start, spread = SPREAD, color = colors.first())
}

private fun DrawScope.arrowOf(
    stop: MapTrack.Stop,
    track: MapTrack,
    way: Offset,
): Float = (stop.width.dp.toPx() * track.arrowLength).coerceAtMost(way.getDistance() / 2)

private fun MapTrack.Stop.shown(pen: PlanePen): Color = color?.let(pen.colors::markOf) ?: Color.Transparent
