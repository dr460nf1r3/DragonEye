package org.dr460nf1r3.dragoneye.core.dashboard.fields

import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation
import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation.Standard
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.junit.Assert.assertEquals
import org.junit.Test

class CellReductionTest {
    private val numbers = Column.Numbers(listOf(0.0, null, 2.0, 2.0))
    private val times = Column.Times(listOf(1_000, null, 5_000))
    private val texts = Column.Texts(listOf("b", null, "a", "b"))

    @Test
    fun `gives all values and each different value`() {
        val all = listOf(CellValue.Number(0.0), CellValue.Missing, CellValue.Number(2.0), CellValue.Number(2.0))

        assertEquals(CellValue.Several(all), numbers.reduced(Standard.ALL_VALUES))
        assertEquals(CellValue.Several(all.take(3)), numbers.reduced(Standard.UNIQUE_VALUES))
        assertEquals(CellValue.Several(emptyList()), Column.Texts(emptyList()).reduced(Standard.ALL_VALUES))
    }

    @Test
    fun `says whether all values are zero or missing`() {
        val cases =
            mapOf(
                listOf(0.0, null, 0.0) to (true to false),
                listOf(0.0, 1.0) to (false to false),
                listOf(null, null) to (false to true),
                listOf(null, Double.NaN) to (false to true),
                emptyList<Double?>() to (false to true),
            )

        cases.forEach { (values, expected) ->
            val column = Column.Numbers(values)
            val (isZero, isNull) = expected
            assertEquals("$values", CellValue.Flag(isZero), column.reduced(Standard.ALL_IS_ZERO))
            assertEquals("$values", CellValue.Flag(isNull), column.reduced(Standard.ALL_IS_NULL))
        }
    }

    @Test
    fun `a place between times is a time, and a distance between them is a number`() {
        assertEquals(CellValue.Time(5_000), times.reduced(Standard.MAX))
        assertEquals(CellValue.Time(3_000), times.reduced(Standard.MEAN))
        assertEquals(CellValue.Time(1_000), times.reduced(Calculation.Percentile(1)))
        assertEquals(CellValue.Number(4_000.0), times.reduced(Standard.RANGE))
        assertEquals(CellValue.Number(2.0), times.reduced(Standard.COUNT))
        assertEquals(CellValue.Missing, Column.Times(emptyList()).reduced(Standard.MIN))
    }

    @Test
    fun `a text has a place and a count, but no size`() {
        assertEquals(CellValue.Text("b"), texts.reduced(Standard.LAST))
        assertEquals(CellValue.Number(2.0), texts.reduced(Standard.DISTINCT_COUNT))
        assertEquals(CellValue.Missing, texts.reduced(Standard.MAX))
    }
}
