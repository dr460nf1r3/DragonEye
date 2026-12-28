package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.MAX_CELLS
import org.dr460nf1r3.dragoneye.core.transform.after
import org.dr460nf1r3.dragoneye.core.transform.frameOf
import org.dr460nf1r3.dragoneye.core.transform.labeled
import org.dr460nf1r3.dragoneye.core.transform.numbers
import org.dr460nf1r3.dragoneye.core.transform.problemOf
import org.dr460nf1r3.dragoneye.core.transform.shownAs
import org.dr460nf1r3.dragoneye.core.transform.texts
import org.dr460nf1r3.dragoneye.core.transform.times
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Ported from packages/grafana-data/src/transformations/transformers/histogram.test.ts of Grafana 13.4.0
 * (Apache-2.0).
 */
class HistogramTest {
    private val series =
        listOf(
            frameOf(
                numbers("A", 1, 2, 3, 4, 5),
                numbers("B", 3, 4, 5, 6, 7).copy(options = FieldOptions(unit = "mph")),
                numbers("C", 5, 6, 7, 8, 9).copy(options = FieldOptions(unit = "short")),
            ),
            frameOf(times("time", 1, 2, 3, 4, 5), numbers("C", 5, 6, 7, 8, 9)),
        )

    @Test
    fun `counts each series with the unit of the first one that has a unit`() {
        val limits = FieldOptions(unit = "mph")
        val expected =
            listOf(
                numbers("xMin", 1, 2, 3, 4, 5, 6, 7, 8, 9).copy(options = limits),
                numbers("xMax", 2, 3, 4, 5, 6, 7, 8, 9, 10).copy(options = limits),
                numbers("A", 1, 1, 1, 1, 1, 0, 0, 0, 0),
                numbers("B", 0, 0, 1, 1, 1, 1, 1, 0, 0),
                numbers("C", 0, 0, 0, 0, 1, 1, 1, 1, 1).copy(options = FieldOptions(unit = "short")),
                numbers("C", 0, 0, 0, 0, 1, 1, 1, 1, 1),
            )

        assertEquals(
            listOf(Frame(refId = "histogram", name = null, fields = expected, type = Frame.Type.HISTOGRAM)),
            series.after("histogram"),
        )
    }

    @Test
    fun `combines all series`() {
        val named =
            series.map { frame -> frame.copy(fields = frame.fields.map { it.shownAs("x").labeled("a" to "b") }) }

        listOf(series, named).forEach { frames ->
            val fields = frames.after(id = "histogram", options = """{"combine": true}""").single().fields
            assertEquals(3, fields.size)
            assertEquals(numbers("count", 1, 1, 2, 2, 4, 3, 3, 2, 2).copy(displayName = "Count"), fields.last())
        }
    }

    @Test
    fun `leaves out missing and infinite values`() {
        val gaps = numbers("F", 1, 2, Double.NaN, 3, null, Double.POSITIVE_INFINITY, 4, Double.NEGATIVE_INFINITY, 5)

        val expected =
            listOf(numbers("xMin", 1, 2, 3, 4, 5), numbers("xMax", 2, 3, 4, 5, 6), numbers("F", 1, 1, 1, 1, 1))
        assertEquals(expected, fieldsOf(gaps))
        assertEquals(listOf(numbers("xMin"), numbers("xMax"), numbers("G")), fieldsOf(numbers("G", Double.NaN, null)))
    }

    @Test
    fun `a missing value can stand for a number`() {
        val zero = FieldOptions(noValue = "0")

        val expected =
            listOf(
                numbers("xMin", 0, 4, 5, 6),
                numbers("xMax", 1, 5, 6, 7),
                numbers("E", 2, 1, 1, 1).copy(options = zero),
            )
        assertEquals(expected, fieldsOf(numbers("E", 4, 5, null, 6, null).copy(options = zero)))
    }

    @Test
    fun `takes the size and the offset from the options`() {
        val values = numbers("v", 0.1, 0.3, 0.6)
        val decimals = FieldOptions(decimals = 2)

        val expected =
            listOf(
                numbers("xMin", 0, 0.25, 0.5).copy(options = decimals),
                numbers("xMax", 0.25, 0.5, 0.75).copy(options = decimals),
                numbers("v", 1, 1, 1),
            )
        listOf("0.25", "\"0.25\"").forEach { size ->
            assertEquals(size, expected, fieldsOf(values, """{"bucketSize": $size}"""))
        }
        val shifted = fieldsOf(numbers("v", 1, 5, 12), """{"bucketSize": 10, "bucketOffset": "2"}""")
        assertEquals(listOf(numbers("xMin", -8, 2, 12), numbers("xMax", 2, 12, 22), numbers("v", 1, 1, 1)), shifted)
    }

    @Test
    fun `equal values and a very large range have a size too`() {
        assertEquals(listOf(numbers("xMin", 5), numbers("xMax", 6), numbers("v", 3)), fieldsOf(numbers("v", 5, 5, 5)))
        val large = fieldsOf(numbers("v", 0, 2e11, 4e12))
        assertEquals(listOf(numbers("xMin", 0, 2e11, 4e12), numbers("v", 1, 1, 1)), listOf(large.first(), large.last()))
    }

    @Test
    fun `without numbers there is no frame and with too many cells an error`() {
        val small = """{"bucketSize": 1}"""
        val many = List(100) { series -> frameOf(numbers("v", *Array(600) { series * 600 + it })) }

        assertEquals(emptyList<Frame>(), listOf(frameOf(texts("a", "b"))).after("histogram"))
        assertEquals("The result has more than $MAX_CELLS cells.", many.problemOf(id = "histogram", options = small))
        assertEquals(null, buildHistogram(many, HistogramOptions(bucketSize = 1.0)))
        assertEquals(100, buildHistogram(many)?.run { counts.size })
    }

    private fun fieldsOf(
        field: Field,
        options: String = "{}",
    ): List<Field> = listOf(frameOf(field)).after("histogram", options).single().fields
}
