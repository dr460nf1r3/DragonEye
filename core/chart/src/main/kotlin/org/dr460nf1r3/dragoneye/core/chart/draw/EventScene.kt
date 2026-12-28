package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.event.AlertMark
import org.dr460nf1r3.dragoneye.core.chart.event.EventMarks
import org.dr460nf1r3.dragoneye.core.chart.event.WORST
import org.dr460nf1r3.dragoneye.core.chart.event.regionBox
import org.dr460nf1r3.dragoneye.core.chart.theme.ChartColors
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.status.outline
import kotlin.math.roundToInt

internal val EVENT_MARK = 10.dp
internal val EVENT_EDGE = 1.dp
private val DASH = 4.dp

/**
 * The places of the marks. A scene has at most one mark of a kind for each place on the pixels, and all objects that
 * the drawing needs, because the drawing runs for each frame.
 */
internal data class EventScene(
    val areas: List<Bar>,
    val lines: List<Line>,
    val ranges: List<Bar>,
    /** All points of one color, with their tips at the top of the row. */
    val points: List<Points>,
    /** The worst one is the last one, so it is above the others. */
    val alerts: List<Alert>,
    val strokes: Strokes,
) {
    data class Bar(
        val left: Float,
        val width: Float,
        val color: Color,
    )

    data class Line(
        val x: Float,
        val color: Color,
    )

    data class Points(
        val path: Path,
        val color: Color,
    )

    data class Alert(
        val bar: Bar,
        val severity: Severity,
        val isFiring: Boolean,
        val outline: Path,
        val edge: Path,
    )

    data class Strokes(
        val dash: PathEffect,
        val pending: Stroke,
    )
}

@Composable
internal fun rememberEventScene(
    marks: EventMarks,
    frame: PlotFrame,
    colors: ChartColors,
): EventScene {
    val density = LocalDensity.current
    return remember(marks, frame.area, frame.window, colors, density) { density.eventScene(marks, frame, colors) }
}

internal fun Density.eventScene(
    marks: EventMarks,
    frame: PlotFrame,
    colors: ChartColors,
): EventScene {
    val annotations = marks.annotations.map { it to colors.colorOf(it.color) }
    val (points, ranges) = annotations.partition { (mark, _) -> mark.end == null }
    val times = annotations.flatMap { (mark, color) -> listOfNotNull(mark.start, mark.end).map { it to color } }
    val shownPoints = points.map { (mark, color) -> EventScene.Line(frame.xOf(mark.start), color) }.onePerPixel()
    return EventScene(
        areas =
            marks.alerts.filter { it.isFiring }.areasIn(frame, colors) +
                ranges
                    .map { (mark, color) -> areaOf(mark.start..(mark.end ?: mark.start), frame, color) }
                    .distinctBy { it.pixels },
        lines =
            times
                .filter { (time, _) -> time in frame.window }
                .map { (time, color) -> EventScene.Line(frame.xOf(time), color) }
                .onePerPixel(),
        ranges =
            ranges
                .map { (mark, color) -> barOf(mark.start..(mark.end ?: mark.start), frame, color) }
                .distinctBy { it.pixels },
        points = shownPoints.groupBy { it.color }.map { (color, tips) -> EventScene.Points(trianglesAt(tips), color) },
        alerts = alertsIn(marks.alerts, frame, colors),
        strokes =
            EventScene.Strokes(
                dash = PathEffect.dashPathEffect(floatArrayOf(DASH.toPx(), DASH.toPx())),
                pending = Stroke(EVENT_LINE.toPx()),
            ),
    )
}

private fun Density.alertsIn(
    marks: List<AlertMark>,
    frame: PlotFrame,
    colors: ChartColors,
): List<EventScene.Alert> {
    val outlines =
        marks.map { it.severity }.distinct().associateWith { it.outline(Size(EVENT_MARK.toPx(), EVENT_MARK.toPx())) }
    val edgeSize = (EVENT_MARK + EVENT_EDGE * 4).toPx()
    val edges = outlines.keys.associateWith { it.outline(Size(edgeSize, edgeSize)) }
    val shapes =
        marks.asSequence().sortedWith(WORST).map { mark ->
            EventScene.Alert(
                bar = barOf(mark.start..mark.end, frame, colors.colorOf(mark.severity)),
                severity = mark.severity,
                isFiring = mark.isFiring,
                outline = outlines.getValue(mark.severity),
                edge = edges.getValue(mark.severity),
            )
        }
    return shapes.distinctBy { it.bar.pixels }.toList().reversed()
}

private fun List<AlertMark>.areasIn(
    frame: PlotFrame,
    colors: ChartColors,
) = asSequence()
    .sortedWith(WORST)
    .map { areaOf(it.start..it.end, frame, colors.colorOf(it.severity)) }
    .distinctBy { it.pixels }
    .toList()

private fun areaOf(
    times: LongRange,
    frame: PlotFrame,
    color: Color,
): EventScene.Bar {
    val left = frame.xOf(times.first).coerceAtLeast(frame.area.left)
    val right = frame.xOf(times.last).coerceAtMost(frame.area.right)
    return EventScene.Bar(left = left, width = right - left, color = color)
}

private fun Density.barOf(
    times: LongRange,
    frame: PlotFrame,
    color: Color,
): EventScene.Bar {
    val box =
        regionBox(
            plotWidth = frame.area.width,
            left = frame.xOf(times.first) - frame.area.left,
            right = frame.xOf(times.last) - frame.area.left,
            minimum = BAR.toPx(),
        )
    return EventScene.Bar(left = box.left + frame.area.left, width = box.width, color = color)
}

private fun Density.trianglesAt(tips: List<EventScene.Line>): Path =
    Path().apply { tips.forEach { addTriangle(x = it.x, top = EVENT_EDGE.toPx(), side = TRIANGLE.toPx()) } }

// The last line of a pixel would hide the ones before it.
private fun List<EventScene.Line>.onePerPixel(): List<EventScene.Line> =
    associateBy { it.x.roundToInt() }.values.toList()

private val EventScene.Bar.pixels: Pair<Int, Int> get() = left.roundToInt() to (left + width).roundToInt()
