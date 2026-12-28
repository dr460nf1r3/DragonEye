package org.dr460nf1r3.dragoneye.core.transform.feature

import org.dr460nf1r3.dragoneye.core.dashboard.fields.numbers
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Axis.Scale
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.transform.MAX_ROWS
import org.dr460nf1r3.dragoneye.core.transform.after
import org.dr460nf1r3.dragoneye.core.transform.frameOf
import org.dr460nf1r3.dragoneye.core.transform.numbers
import org.dr460nf1r3.dragoneye.core.transform.problemOf
import org.dr460nf1r3.dragoneye.core.transform.texts
import org.dr460nf1r3.dragoneye.core.transform.times
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * From values to cells.
 *
 * Some cases are ported from public/app/features/transformers/calculateHeatmap/heatmap.test.ts of
 * Grafana 13.4.0 (AGPL-3.0-only).
 */
class HeatmapCalculationTest {
    private val time = times("time", 0, 5, 10, 15, 20)

    @Test
    fun `the cells have the unit of the values`() {
        val temperature = numbers("temp", 1.1, 2.2, 3.3, 4.4).copy(options = FieldOptions(unit = "m2"))
        val cells = listOf(frameOf(times("time", 1, 2, 3, 4), temperature)).after(HEATMAP).single()

        assertEquals(Frame.Type.HEATMAP_CELLS, cells.type)
        assertEquals("temp", cells.name)
        assertEquals(listOf("xMin", "yMin", "Count"), cells.fields.map { it.name })
        assertEquals(listOf(null, "m2", "short"), cells.fields.map { it.options.unit })
        assertEquals(
            Scale.Linear,
            cells.verticalScale(),
        )
    }

    @Test
    fun `counts the values of each cell, also those of an empty one`() {
        val cells =
            listOf(frameOf(time, numbers("a", 1, 2, 11, 1, 25)), frameOf(time, numbers("b", 9, null, 12, 3, 21)))
                .after(
                    HEATMAP,
                    options = bucketsOf(mode = "size", x = "10ms", y = "10"),
                )

        val expected =
            listOf(
                times("xMin", 0, 0, 0, 10, 10, 10, 20, 20, 20),
                numbers("yMin", 0, 10, 20, 0, 10, 20, 0, 10, 20),
                numbers("Count", 3, 0, 0, 2, 2, 0, 0, 0, 2),
            )
        assertEquals(expected.map { it.name to it.column }, cells.single().fields.map { it.name to it.column })
    }

    @Test
    fun `a number of buckets is made into a nice size`() {
        val values = numbers("a", 0, 10, 20, 45, 99)
        val cells =
            listOf(frameOf(times("time", 0, 60_000, 120_000, 180_000, 3_600_000), values))
                .after(
                    HEATMAP,
                    options = bucketsOf(mode = "count", x = "5", y = "4"),
                )

        assertEquals(List(5) { it * 900_000L }, cells.single().distinctOf(0).map { it?.toLong() })
        assertEquals(listOf(0.0, 30.0, 60.0, 90.0), cells.single().distinctOf(1))
    }

    @Test
    fun `a logarithmic axis has buckets of the exponent and no place for zero`() {
        val scale = """{"type": "log", "log": 2}"""
        val cells =
            listOf(frameOf(time, numbers("a", 1, 3, 0, -5, 9)))
                .after(HEATMAP, options = """{"xBuckets": {"value": "100"}, "yBuckets": {"scale": $scale}}""")
                .single()

        assertEquals(numbers("", 1, 2, 4, 8).column, cells.fields[1].column)
        assertEquals(numbers("", 1, 1, 0, 1).column, cells.fields[2].column)
        assertEquals(
            Scale.Logarithmic(base = 2),
            cells.verticalScale(),
        )
        val halves =
            listOf(frameOf(time, numbers("a", 1, 3, 0, -5, 4)))
                .after(
                    HEATMAP,
                    options = """{"xBuckets": {"value": "100"}, "yBuckets": {"value": "2", "scale": $scale}}""",
                )
        assertEquals(
            5,
            halves.single().distinctOf(1).size,
        )
    }

    @Test
    fun `a small power of the base is the limit of its own bucket`() {
        val scale = """{"type": "log", "log": 2}"""
        val powers = numbers("a", 1.0 / (1 shl 29), 1.0 / (1 shl 28))
        val cells =
            listOf(frameOf(times("time", 0, 0), powers))
                .after(HEATMAP, options = """{"yBuckets": {"scale": $scale}}""")

        assertEquals(powers.column, cells.single().fields[1].column)
    }

    @Test
    fun `the window of the panel decides the horizontal limits`() {
        val outcome =
            calculateHeatmapFromData(
                frames = listOf(frameOf(time, numbers("a", 1, 1, 1, 1, 1))),
                options = HeatmapBuckets(xBuckets = HeatmapAxis(mode = HeatmapAxis.Mode.SIZE, value = "10")),
                window = 10L..39L,
            )

        val cells = (outcome as Outcome.Success).value
        assertEquals(times("", 10, 20, 30).column, cells.fields[0].column)
        assertEquals(numbers("", 2, 1, 0).column, cells.fields[2].column)
    }

    @Test
    fun `says why there are no cells`() {
        val input = listOf(frameOf(time, numbers("a", 1, 2, 3, 4, 5)))

        assertEquals("no heatmap fields found", listOf(frameOf(numbers("a", 1))).problemOf(HEATMAP))
        assertEquals("no heatmap fields found", listOf(frameOf(time, texts("a", "1"))).problemOf(HEATMAP))
        assertEquals("no values found", listOf(frameOf(times("t", 1), numbers("a", null))).problemOf(HEATMAP))
        assertEquals(
            "X axis only supports linear buckets",
            input.problemOf(HEATMAP, options = """{"xBuckets": {"scale": {"type": "log", "log": 10}}}"""),
        )
    }

    @Test
    fun `stops before it makes too many cells`() {
        val outcome =
            calculateHeatmapFromData(
                frames = listOf(frameOf(times("time", 0, 86_400_000), numbers("a", 1, 100))),
                options = HeatmapBuckets(xBuckets = HeatmapAxis(mode = HeatmapAxis.Mode.SIZE, value = "1")),
            )

        assertEquals(Outcome.Failure(StackError.TooManyRows(MAX_ROWS)), outcome)
    }

    @Test
    fun `can keep the original data`() {
        val input = listOf(frameOf(time, numbers("a", 1, 2, 3, 4, 5)))
        val result = input.after(HEATMAP, options = """{"keepOriginalData": true}""")

        assertEquals(input, result.drop(1))
        assertEquals(Frame.Type.HEATMAP_CELLS, result.first().type)
    }

    @Test
    fun `a step of the exponent without a limit is one bucket`() {
        val scale = """{"type": "log", "log": 2}"""
        val options = """{"yBuckets": {"scale": $scale, "value": "5e-324"}}"""
        val cells = listOf(frameOf(times("time", 0, 0), numbers("a", 1, 4))).after(HEATMAP, options = options)

        assertEquals(numbers("", 2).column, cells.single().fields[2].column)
    }

    private fun Frame.verticalScale(): Scale? {
        val graph = fields[1].options.graph
        return graph?.axis?.scale
    }

    private fun bucketsOf(
        mode: String,
        x: String,
        y: String,
    ): String = """{"xBuckets": {"mode": "$mode", "value": "$x"}, "yBuckets": {"mode": "$mode", "value": $y}}"""

    private fun Frame.distinctOf(field: Int): List<Double?> = fields[field].column.numbers().distinct()

    private companion object {
        const val HEATMAP = "heatmap"
    }
}
