package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import org.dr460nf1r3.dragoneye.core.chart.data.ChartSeries
import org.dr460nf1r3.dragoneye.core.chart.math.Extent
import org.dr460nf1r3.dragoneye.core.chart.math.PlotPoint
import org.dr460nf1r3.dragoneye.core.chart.math.TimedValue
import org.dr460nf1r3.dragoneye.core.chart.math.ValueScale
import org.dr460nf1r3.dragoneye.core.chart.math.downsample
import org.dr460nf1r3.dragoneye.core.chart.math.runs
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Drawing

/** The geometry of one series on the screen. It is made once for each size and each result. */
internal data class SeriesShape(
    val line: Path,
    val area: Path,
    val bars: List<Rect>,
    val points: List<Offset>,
)

internal fun seriesShape(
    series: ChartSeries,
    frame: PlotFrame,
    scale: ValueScale,
    sizes: ShapeSizes,
): SeriesShape {
    val columns = frame.area.width.toInt()
    val samples = series.extents.map { it.withPlaceOn(scale) }
    val runs = samples.runs(series.style.gaps).map { it.downsample(frame.window, columns) }.filter { it.isNotEmpty() }
    val line = Path()
    val area = Path()
    if (series.style.drawing == Drawing.LINE) {
        runs.filter { it.size > 1 }.forEach { run ->
            line.addCurve(run.topLine(frame, scale), series.style.interpolation)
            area.addArea(run = run, series = series, frame = frame, scale = scale)
        }
    }
    val visible = runs.flatten().filter { it.time in frame.window }
    return SeriesShape(
        line = line,
        area = area,
        bars =
            if (series.style.drawing ==
                Drawing.BARS
            ) {
                barsOf(points = visible, frame = frame, scale = scale, sizes = sizes)
            } else {
                emptyList()
            },
        points =
            pointsOf(series, runs, isCrowded = visible.size > columns / (2 * sizes.pointDiameter))
                .filter { it.time in frame.window }
                .map { Offset(x = frame.xOf(it.time), y = frame.yOf(it.top, scale)) },
    )
}

// Zero and negative values have no place on a logarithmic axis, so they are a gap.
private fun TimedValue<Extent>.withPlaceOn(scale: ValueScale): TimedValue<Extent> =
    if (value != null && scale.fraction(value.top).isNaN()) copy(value = null) else this

private fun Path.addArea(
    run: List<PlotPoint>,
    series: ChartSeries,
    frame: PlotFrame,
    scale: ValueScale,
) {
    addCurve(run.topLine(frame, scale), series.style.interpolation)
    val base = run.asReversed().map { Offset(x = frame.xOf(it.time), y = frame.startOf(it.base, scale)) }
    lineTo(x = base.first().x, y = base.first().y)
    curveThrough(base, series.style.interpolation.reversed())
    close()
}
