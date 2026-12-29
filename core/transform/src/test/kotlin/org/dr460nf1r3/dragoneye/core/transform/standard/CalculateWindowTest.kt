package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.transform.frameOf
import org.dr460nf1r3.dragoneye.core.transform.numbers
import org.dr460nf1r3.dragoneye.core.transform.problemOf
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Windows before a row and around it. Ported from
 * packages/grafana-data/src/transformations/transformers/calculateField.test.ts of Grafana 13.4.0 (Apache-2.0).
 */
class CalculateWindowTest {
    @Test
    fun `an old value stays in the trailing window as long as no new one comes`() {
        assertEquals(listOf(1.0, 1.5, 1.5, 2.5), trailing(1, 2, null, 4, size = "0.5"))
    }

    @Test
    fun `calculates a centered mean`() {
        assertEquals(listOf(1.5, 2.0, 2.5), centered(1, 2, 3, size = "1"))
        assertEquals(listOf(1.0, 1.5, 2.5), centered(1, 2, 3, size = "0.5"))
        assertEquals(listOf(2.0, 2.0, 2.0), centered(1, 2, 3, size = "5"))
        assertEquals(listOf(1.5, 2.0, 3.0, 3.5), centered(1, 2, 3, 4))
        assertEquals(listOf(1.0, 1.5, 4.5, 4.5), centered(1, null, 2, 7))
        assertEquals(listOf(0.0, 0.0, 0.0, 0.0), centered(null, null, null, null))
    }

    @Test
    fun `calculates a trailing mean`() {
        assertEquals(listOf(1.0, 1.5, 2.0), trailing(1, 2, 3, size = "1"))
        assertEquals(listOf(1.0, 1.0, 1.5, 4.5), trailing(1, null, 2, 7))
        assertEquals(
            listOf(1.0, 1.0, 3.0, 3.5, 4.5),
            trailing(1, null, 3, 4, 5, size = """2, "windowSizeMode": "fixed""""),
        )
    }

    @Test
    fun `calculates a moving variance and deviation`() {
        assertClose(listOf(0.0, 0.25, 2 / 3.0), actual = trailing(1, 2, 3, size = "1", reducer = "variance"))
        assertClose(listOf(0.0, 0.0, 0.25, 0.25), actual = trailing(1, null, 2, 3, reducer = "variance"))
        assertClose(listOf(0.0, 0.0, 0.25, 2 / 3.0), actual = trailing(null, 1, 2, 3, reducer = "variance"))
        assertClose(listOf(0.5, sqrt(2 / 3.0), 0.5), actual = centered(1, 2, 3, size = "1", reducer = "stdDev"))
        assertClose(listOf(0.0, 0.5, 0.5, 0.5), actual = centered(1, null, 2, 3, reducer = "stdDev"))
    }

    @Test
    fun `an infinite value has no variance as long as it is in the window`() {
        val values =
            trailing(1, Double.POSITIVE_INFINITY, 2, 4, size = """2, "windowSizeMode": "fixed"""", reducer = "variance")

        assertClose(listOf(0.0, Double.NaN, Double.NaN, 1.0), actual = values)
    }

    @Test
    fun `a long window has the same variance as its values`() {
        val random = Random(1)
        val values = List(2000) { 1e9 + random.nextDouble() }
        val size = """100, "windowSizeMode": "fixed""""
        val expected = values.indices.map { last -> values.take(last + 1).takeLast(100).variance() }

        assertClose(expected, actual = trailing(*values.toTypedArray(), size = size, reducer = "variance"))
    }

    @Test
    fun `without settings, the window has a tenth of the rows`() {
        val frame = frameOf(numbers("x", *(1..20).toList().toTypedArray()))
        val added = calculated(frame, options = """"mode": "windowFunctions", "window": {}""").single().fields.last()

        assertEquals("trailing moving mean", added.name)
        assertEquals(19.5, added.values().last() ?: 0.0, 0.0)
    }

    @Test
    fun `a wrong size and an unknown calculation are problems`() {
        val problems =
            listOf(""""windowSize": 0""", """"reducer": "max"""").map { window ->
                listOf(SERIES_A)
                    .problemOf("calculateField", options = """{"mode": "windowFunctions", "window": {$window}}""")
            }

        val expected = listOf("Window size must be larger than 0", "Unsupported reducer: max")
        assertEquals(expected.map { "Add field from calculation transformation - $it" }, problems)
    }

    private fun centered(
        vararg values: Number?,
        size: String = "0.75",
        reducer: String = "mean",
    ) = moving(alignment = "centered", values = values.toList(), size = size, reducer = reducer)

    private fun trailing(
        vararg values: Number?,
        size: String = "0.75",
        reducer: String = "mean",
    ) = moving(alignment = "trailing", values = values.toList(), size = size, reducer = reducer)

    private fun moving(
        alignment: String,
        values: List<Number?>,
        size: String,
        reducer: String,
    ): List<Double?> {
        val window = """{"windowAlignment": "$alignment", "field": "x", "windowSize": $size, "reducer": "$reducer"}"""
        val frame = frameOf(numbers("x", *values.toTypedArray()))
        val field =
            calculated(frame, options = """"mode": "windowFunctions", "window": $window""").single().fields.last()
        assertEquals("$alignment moving $reducer(x)", field.name)
        return field.values()
    }

    private fun Field.values() = (column as Column.Numbers).values

    private fun List<Double>.variance(): Double = map { it - average() }.sumOf { it * it } / size

    private fun assertClose(
        expected: List<Double>,
        actual: List<Double?>,
    ) {
        assertArrayEquals(expected.toDoubleArray(), actual.filterNotNull().toDoubleArray(), 1e-6)
    }
}
