package org.dr460nf1r3.dragoneye.core.chart.draw

import org.dr460nf1r3.dragoneye.core.chart.data.fieldsOf
import org.dr460nf1r3.dragoneye.core.chart.data.panelOf
import org.dr460nf1r3.dragoneye.core.chart.data.seriesOf
import org.dr460nf1r3.dragoneye.core.chart.data.timeSeriesModel
import org.dr460nf1r3.dragoneye.core.chart.math.PlotPoint
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Drawing
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Points
import org.junit.Assert.assertEquals
import org.junit.Test

/** The option "Show points" as the documentation of the time series panel describes it. */
class SeriesPointsTest {
    private val line = listOf(0L, 10L).map { PlotPoint(time = it, base = 0.0, top = 1.0) }
    private val alone = PlotPoint(time = 30, base = 0.0, top = 1.0)

    @Test
    fun `auto shows the points until there are too many`() {
        assertEquals(line + alone, pointsWith(Points.AUTO))
        assertEquals(listOf(alone), pointsWith(Points.AUTO, isCrowded = true))
    }

    @Test
    fun `always and never do not look at the number of samples`() {
        assertEquals(line + alone, pointsWith(Points.ALWAYS, isCrowded = true))
        assertEquals(emptyList<PlotPoint>(), pointsWith(Points.NEVER))
    }

    @Test
    fun `a series of points has them always, and bars need none`() {
        assertEquals(line + alone, pointsWith(Points.NEVER, Drawing.POINTS, isCrowded = true))
        assertEquals(emptyList<PlotPoint>(), pointsWith(Points.AUTO, Drawing.BARS))
    }

    private fun pointsWith(
        points: Points,
        drawing: Drawing = Drawing.LINE,
        isCrowded: Boolean = false,
    ): List<PlotPoint> {
        val panel = panelOf(options = FieldOptions(graph = GraphStyle(drawing = drawing, points = points)))
        val series = timeSeriesModel(fieldsOf(seriesOf("a", listOf(1.0)), panel = panel), window = null).series.single()
        return pointsOf(series, runs = listOf(line, listOf(alone)), isCrowded = isCrowded)
    }
}
