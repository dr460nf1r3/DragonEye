package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import org.dr460nf1r3.dragoneye.core.chart.math.PlotPoint
import org.dr460nf1r3.dragoneye.core.chart.math.ValueScale
import org.dr460nf1r3.dragoneye.core.chart.math.monotoneSlopes
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Interpolation

private const val THIRD = 3f

/** Adds a line through all points. The path must already be at the first one. */
internal fun Path.curveThrough(
    points: List<Offset>,
    interpolation: Interpolation,
) {
    when (interpolation) {
        Interpolation.LINEAR -> {
            points.drop(1).forEach { lineTo(x = it.x, y = it.y) }
        }

        Interpolation.SMOOTH -> {
            smoothCurve(points)
        }

        Interpolation.STEP_AFTER -> {
            points.zipWithNext().forEach { (from, to) ->
                lineTo(x = to.x, y = from.y)
                lineTo(x = to.x, y = to.y)
            }
        }

        Interpolation.STEP_BEFORE -> {
            points.zipWithNext().forEach { (from, to) ->
                lineTo(x = from.x, y = to.y)
                lineTo(x = to.x, y = to.y)
            }
        }
    }
}

private fun Path.smoothCurve(points: List<Offset>) {
    val slopes =
        monotoneSlopes(
            horizontal =
                points.map {
                    it.x.toDouble()
                },
            vertical = points.map { it.y.toDouble() },
        ).map { it.toFloat() }
    points.zip(slopes).zipWithNext().forEach { (start, end) ->
        val (from, startSlope) = start
        val (to, endSlope) = end
        val third = (to.x - from.x) / THIRD
        cubicTo(
            x1 = from.x + third,
            y1 = from.y + third * startSlope,
            x2 = to.x - third,
            y2 = to.y - third * endSlope,
            x3 = to.x,
            y3 = to.y,
        )
    }
}

/** The upper side of the points on the screen. */
internal fun List<PlotPoint>.topLine(
    frame: PlotFrame,
    scale: ValueScale,
): List<Offset> = map { point -> Offset(x = frame.xOf(point.time), y = frame.yOf(point.top, scale)) }

/** Starts a new line at the first point. */
internal fun Path.addCurve(
    points: List<Offset>,
    interpolation: Interpolation,
) {
    moveTo(x = points.first().x, y = points.first().y)
    curveThrough(points, interpolation)
}

/** The way back along the lower side of an area, where a step has its corner on the other side. */
internal fun Interpolation.reversed(): Interpolation =
    when (this) {
        Interpolation.STEP_AFTER -> Interpolation.STEP_BEFORE
        Interpolation.STEP_BEFORE -> Interpolation.STEP_AFTER
        Interpolation.LINEAR, Interpolation.SMOOTH -> this
    }
