package org.dr460nf1r3.dragoneye.core.chart.plot

import org.dr460nf1r3.dragoneye.core.chart.PanelScene
import org.dr460nf1r3.dragoneye.core.chart.data.columnOf
import org.dr460nf1r3.dragoneye.core.chart.data.frameOf
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_LEGEND
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleData
import org.dr460nf1r3.dragoneye.core.chart.sample.samplePanel
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column.Numbers
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis
import org.dr460nf1r3.dragoneye.core.dashboard.model.PointStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.PointStyle.Marks
import org.dr460nf1r3.dragoneye.core.dashboard.model.XyChartContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.XyChartContent.Series
import kotlin.math.sin

private const val ROOMS = 24

internal val ROOM_ROWS: Frame =
    frameOf(
        columnOf("people", roomNumbers { 4.0 + it * 4 }),
        columnOf("room heat", roomNumbers { 18.0 + it * 0.25 + it * 7 % 5 }),
        columnOf("room noise", roomNumbers { 32.0 + it * 0.9 - it * 5 % 7 }),
        columnOf("area", roomNumbers { 20.0 + it * 11 % 24 * 6 }),
    )

private fun roomNumbers(valueOf: (Int) -> Double) = Numbers(List(ROOMS, valueOf))

/** The heat of each room against its people. The area of a point is the one of the room, and its colour the noise. */
internal fun rooms(
    rows: List<Frame> = listOf(ROOM_ROWS),
    series: Series = Series(size = Matcher.ByName("area"), color = Matcher.ByName("room noise")),
): PanelScene =
    PanelScene(
        samplePanel(
            XyChartContent(SAMPLE_LEGEND, series = listOf(series)),
            title = "Rooms",
            overrides =
                listOf(
                    optionsOf("people", FieldOptions(graph = GraphStyle(axis = Axis(label = "People")))),
                    optionsOf("room heat", FieldOptions(unit = "celsius")),
                    optionsOf(
                        "area",
                        FieldOptions(unit = "areaM2", points = PointStyle(smallest = 6.0, largest = 24.0)),
                    ),
                    optionsOf("room noise", FieldOptions(unit = "dB", color = FieldColor("continuous-BlPu", null))),
                ),
        ),
        sampleData(*rows.toTypedArray()),
    )

/** The heat and the noise as two series: squares with a dashed line, and circles. */
internal fun twoSeries(): PanelScene =
    PanelScene(
        samplePanel(
            XyChartContent(SAMPLE_LEGEND),
            title = "Rooms",
            overrides =
                listOf(
                    optionsOf(
                        "room noise",
                        FieldOptions(
                            points =
                                PointStyle(
                                    marks = Marks.POINTS_AND_LINES,
                                    shape = PointStyle.Shape.SQUARE,
                                    diameter = 8.0,
                                    line = PointStyle.Line(listOf(6.0, 4.0)),
                                ),
                        ),
                    ),
                    optionsOf("room heat", FieldOptions(points = PointStyle(diameter = 10.0))),
                ),
        ),
        sampleData(ROOM_ROWS.copy(fields = ROOM_ROWS.fields.dropLast(1))),
    )

internal fun manyPoints(count: Int): PanelScene {
    val x = columnOf("x", Numbers(List(count) { it.toDouble() }))
    val y = columnOf("y", Numbers(List(count) { sin(it / 2_000.0) * (it % 97) }))
    return PanelScene(samplePanel(XyChartContent(SAMPLE_LEGEND), title = "Many"), sampleData(frameOf(x, y)))
}
