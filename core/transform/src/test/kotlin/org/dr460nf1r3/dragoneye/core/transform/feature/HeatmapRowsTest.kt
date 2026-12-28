package org.dr460nf1r3.dragoneye.core.transform.feature

import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis.Scale
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.transform.frameOf
import org.dr460nf1r3.dragoneye.core.transform.labeled
import org.dr460nf1r3.dragoneye.core.transform.numbers
import org.dr460nf1r3.dragoneye.core.transform.texts
import org.dr460nf1r3.dragoneye.core.transform.times
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Some cases are ported from public/app/features/transformers/calculateHeatmap/heatmap.test.ts of
 * Grafana 13.4.0 (AGPL-3.0-only).
 *
 * The buckets of the source become cells.
 */
class HeatmapRowsTest {
    @Test
    fun `each row of the frame gives a cell for each bucket`() {
        val unit = FieldOptions(unit = "m2")
        val source =
            frameOf(
                times("time", 1, 2, 3),
                numbers("A", 1.1, 1.2, 1.3).copy(options = unit, displayName = "legend"),
                numbers("B", 2.1, 2.2, 2.3).copy(options = unit),
                numbers("C", 3.1, 3.2, 3.3).copy(options = unit),
            )

        val rows = cellsOf(source, HeatmapRowOptions(valueName = "Speed"))
        val expected =
            frameOf(
                times("xMax", 1, 1, 1, 2, 2, 2, 3, 3, 3),
                numbers("y", 0, 1, 2, 0, 1, 2, 0, 1, 2).copy(options = FieldOptions(unit = "short")),
                numbers("Speed", 1.1, 2.1, 3.1, 1.2, 2.2, 3.2, 1.3, 2.3, 3.3).copy(options = unit),
            ).copy(type = Frame.Type.HEATMAP_CELLS)
        assertEquals(expected, rows.frame)
        assertEquals(HeatmapBucketNames(display = listOf("legend", "B", "C")), rows.names)
    }

    @Test
    fun `a frame without numbers is an error`() {
        val outcome = rowsToCellsHeatmap(frameOf(times("time", 1), texts("label", "a")))

        val reason = "No numeric fields found for heatmap"
        assertEquals(Outcome.Failure(StackError.TransformationFailed(id = "heatmap", reason = reason)), outcome)
    }

    @Test
    fun `the last two buckets say how large the next one is`() {
        val cases =
            mapOf(
                listOf(1.0, 2.0, 4.0, 8.0) to 2.0,
                listOf(1.0, 10.0, 100.0, 1000.0) to 10.0,
                listOf(1.0, 2.5, 6.25) to 2.5,
                listOf(5.0) to 1.5,
                emptyList<Double>() to 1.5,
                listOf(10.0, 5.0) to 1.5,
                listOf(0.0, 5.0) to 1.5,
                listOf(5.0, Double.POSITIVE_INFINITY) to 1.5,
            )

        cases.forEach { (buckets, factor) -> assertEquals("$buckets", factor, bucketFactor(buckets), 0.0) }
        assertEquals(3.0, bucketFactor(listOf(5.0), default = 3.0), 0.0)
    }

    @Test
    fun `a numeric scale takes the limits from the labels`() {
        val source =
            frameOf(
                times("time", 1000, 2000),
                numbers("a", 10, 15).labeled("le" to "1"),
                numbers("b", 20, 25).labeled("le" to "10"),
                numbers("c", 30, 35).labeled("le" to "100"),
            )

        val rows = cellsOf(source, HeatmapRowOptions(scale = Scale.Linear))
        val expected =
            listOf(
                times("xMax", 1000, 1000, 1000, 2000, 2000, 2000),
                numbers("yMin", 1, 10, 100, 1, 10, 100),
                numbers("yMax", 10, 100, 1000, 10, 100, 1000),
                numbers("count", 10, 20, 30, 15, 25, 35),
            )
        assertEquals(expected, rows.frame.fields)
        assertNull(rows.names)
    }

    @Test
    fun `a numeric scale takes the limits from the names if there is no label`() {
        val scales =
            listOf(Scale.Linear, Scale.Logarithmic(10), Scale.SymmetricLogarithmic(base = 10, linearThreshold = 1.0))

        scales.forEach { scale ->
            val rows = cellsOf(bucketsOf("1", "2", "4"), HeatmapRowOptions(scale = scale))
            assertEquals(numbers("yMax", 2, 4, 8), rows.frame.fields[2])
            assertNull(rows.names)
        }
        val fromZero = cellsOf(bucketsOf("-1", "0"), HeatmapRowOptions(scale = Scale.Linear))
        assertEquals(numbers("yMax", 0, 1.5), fromZero.frame.fields[2])
    }

    @Test
    fun `the unit of a numeric scale is that of the values`() {
        val milliseconds = FieldOptions(unit = "ms")
        val source = bucketsOf("1", "10")
        val withUnit = source.copy(fields = source.fields.map { it.copy(options = milliseconds) })
        val options = HeatmapRowOptions(scale = Scale.Linear, valueName = "Temperature")

        assertEquals(FieldOptions(), cellsOf(source, options).frame.fields[1].options)
        assertEquals(milliseconds, cellsOf(withUnit, options).frame.fields[1].options)
        assertEquals(
            "Temperature",
            cellsOf(source, options).fieldNames().last(),
        )
    }

    @Test
    fun `buckets without numbers keep their names`() {
        val rows = cellsOf(bucketsOf("low", "high"))

        assertEquals(listOf("low", "high"), rows.names?.display)
        assertEquals(
            "short",
            rows.unitOfBuckets(),
        )
        assertEquals(
            "Value",
            rows.frame.fields
                .last()
                .name,
        )
    }

    @Test
    fun `the label says on which side of its limit a bucket is`() {
        val lower = frameOf(times("time", 1), numbers("0.5", 1).labeled("le" to "0.5"), numbers("x", 2))
        val upper = frameOf(times("time", 1), numbers("0.5", 1).labeled("ge" to "0.5"))

        assertEquals("yMax", cellsOf(lower).frame.fields[1].name)
        assertEquals("yMin", cellsOf(upper).frame.fields[1].name)
        assertEquals("y", cellsOf(lower, HeatmapRowOptions(HeatmapCellLayout.UNKNOWN)).frame.fields[1].name)
        assertEquals("yMin", cellsOf(lower, HeatmapRowOptions(HeatmapCellLayout.GE)).frame.fields[1].name)
        assertEquals("yMax", cellsOf(upper, HeatmapRowOptions(HeatmapCellLayout.LE)).frame.fields[1].name)
        assertEquals("yMax", cellsOf(lower, HeatmapRowOptions(HeatmapCellLayout.AUTO)).frame.fields[1].name)
        val names = cellsOf(lower).names
        assertEquals("le" to listOf("0.5", ""), names?.labelName to names?.labels)
        assertEquals("0.0", names?.lowest)
    }

    @Test
    fun `formats the limits as values`() {
        val source = frameOf(times("time", 1), numbers("5", 1).labeled("le" to "5"), numbers("+Inf", 2))
        val names = cellsOf(source, HeatmapRowOptions(format = { "$it s" })).names

        assertEquals("0.0 s", names?.lowest)
        assertEquals("+Inf", names?.run { display.last() })
        assertEquals(
            "1.0 s",
            cellsOf(bucketsOf("1"), HeatmapRowOptions(format = { "$it s" })).names?.run { display.single() },
        )
    }

    private fun bucketsOf(vararg names: String): Frame =
        frameOf(*(listOf<Field>(times("time", 1000)) + names.map { numbers(it, 10) }).toTypedArray())

    private fun HeatmapRowCells.unitOfBuckets(): String? {
        val options = frame.fields[1].options
        return options.unit
    }

    private fun HeatmapRowCells.fieldNames() = frame.fields.map { it.name }

    private fun cellsOf(
        frame: Frame,
        options: HeatmapRowOptions = HeatmapRowOptions(),
    ): HeatmapRowCells = (rowsToCellsHeatmap(frame, options) as Outcome.Success).value
}
