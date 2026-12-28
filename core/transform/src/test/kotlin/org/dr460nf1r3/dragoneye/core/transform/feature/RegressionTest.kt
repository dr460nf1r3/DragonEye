package org.dr460nf1r3.dragoneye.core.transform.feature

import org.dr460nf1r3.dragoneye.core.dashboard.fields.matches
import org.dr460nf1r3.dragoneye.core.dashboard.fields.numbers
import org.dr460nf1r3.dragoneye.core.dashboard.fields.sourceName
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher
import org.dr460nf1r3.dragoneye.core.transform.after
import org.dr460nf1r3.dragoneye.core.transform.frameOf
import org.dr460nf1r3.dragoneye.core.transform.numbers
import org.dr460nf1r3.dragoneye.core.transform.problemOf
import org.dr460nf1r3.dragoneye.core.transform.rows
import org.dr460nf1r3.dragoneye.core.transform.texts
import org.dr460nf1r3.dragoneye.core.transform.times
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The trend of a series.
 *
 * Some cases are ported from public/app/features/transformers/regression/regression.test.ts of
 * Grafana 13.4.0 (AGPL-3.0-only).
 */
class RegressionTest {
    private val time = times("time", 0, 1, 2, 3, 4, 5)
    private val line = numbers("value", 0, 1, 2, 3, 4, 5)
    private val hill = numbers("value", 0, 1, 2, 2, 1, 0)

    @Test
    fun `a line is its own trend`() {
        val input = listOf(frameOf(time, line, name = "data"))

        val predicted =
            frameOf(
                time,
                line.copy(name = "value predicted", displayName = "Linear regression value"),
                name = "Linear regression",
                refId = "",
            )
        assertEquals(input + predicted, input.after(REGRESSION, options = optionsOf(""""predictionCount": 6""")))
    }

    @Test
    fun `the trend of a symmetric hill is flat`() {
        val trend = trendOf(time, y = hill, options = """"predictionCount": 6, "modelType": "linear"""")

        assertEquals(numbers("", 1, 1, 1, 1, 1, 1).column, trend.last().column)
    }

    @Test
    fun `fits a quadratic function`() {
        val input = listOf(frameOf(time, hill, name = "data"))
        val options = optionsOf(""""predictionCount": 6, "modelType": "polynomial", "degree": 2""")
        val trend = input.after(REGRESSION, options = options).last()

        assertEquals("Quadratic polynomial regression", trend.name)
        assertValues(listOf(-0.0714, 1.2143, 1.8571, 1.8571, 1.2143, -0.0714), trend.fields.last(), delta = 0.001)
    }

    @Test
    fun `the last point is the last one of the data`() {
        val trend =
            trendOf(
                numbers("time", 0, 1, 2, 3, 4),
                y = numbers("value", 1, 1, 1, 1, 1),
                options = """"predictionCount": 10, "modelType": "polynomial"""",
            )

        assertValues(List(9) { it * 4 / 9.0 } + 4.0, trend.first(), delta = 1e-9)
        assertValues(List(10) { 1.0 }, trend.last(), delta = 1e-9)
    }

    @Test
    fun `a missing value and NaN do not count`() {
        val trend =
            trendOf(
                numbers("time", 0, 1, 2, null, 3, 4, 5),
                y = numbers("value", 0, 1, 2, 7, 3, Double.NaN, null),
                options = """"predictionCount": 6""",
            )

        assertEquals(numbers("", 0, 1, 2, 3, 4, 5).column, trend.last().column)
    }

    @Test
    fun `the name of the trend is not that of the series`() {
        val result = listOf(frameOf(time, line)).after(REGRESSION, options = optionsOf(""))
        val matcher = Matcher.ByNames(setOf("value"))

        assertEquals(listOf(true, false), result.map { matcher.matches(it.fields.last(), it, result) })
        assertEquals("Linear regression value", sourceName(result.last().fields.last(), result.last(), result))
    }

    @Test
    fun `the trend of a series without a name has the name of the regression`() {
        val result =
            listOf(frameOf(time, line.copy(name = "Value")))
                .after(REGRESSION, options = """{"xFieldName": "time", "yFieldName": "Value"}""")

        assertEquals("Linear regression", sourceName(result.last().fields.last(), result.last(), result))
        assertEquals(
            100,
            result.last().rows,
        )
    }

    @Test
    fun `a time of today does not make the polynomial wrong`() {
        val start = 1_798_416_000_000
        val hours = List(200) { start + it * 3_600_000L }
        val values = List(200) { 3.0 + 2.0 * it - 0.01 * it * it }
        val trend =
            trendOf(
                times("time", *hours.toTypedArray()),
                y = numbers("value", *values.toTypedArray()),
                options = """"predictionCount": 200, "modelType": "polynomial", "degree": 10""",
            )

        assertEquals(times("time", *hours.toTypedArray()), trend.first())
        assertValues(values, trend.last(), delta = 1e-6)
    }

    @Test
    fun `says why there is no trend`() {
        val input = listOf(frameOf(line), frameOf(time))
        val two = listOf(frameOf(times("time", 1, 2), numbers("value", 1, 2)))

        assertEquals(
            "X and Y fields must be part of the same frame",
            input.problemOf(REGRESSION, options = optionsOf("")),
        )
        assertEquals(
            "The degree is higher than the values permit",
            two.problemOf(REGRESSION, options = optionsOf(""""modelType": "polynomial"""")),
        )
        assertEquals(
            "The degree must be from 1 to 10",
            two.problemOf(REGRESSION, options = optionsOf(""""modelType": "polynomial", "degree": 5000""")),
        )
        assertEquals(
            "The number of points must be at least 1",
            two.problemOf(REGRESSION, options = optionsOf(""""predictionCount": 0""")),
        )
    }

    @Test
    fun `changes nothing without the fields or the model`() {
        val input = listOf(frameOf(time, line))
        val empty = listOf(frameOf(times("time"), numbers("value")), frameOf(texts("value", "a")))

        assertEquals(input, input.after(REGRESSION))
        assertEquals(input, input.after(REGRESSION, options = optionsOf(""""modelType": "cubist"""")))
        assertEquals(empty, empty.after(REGRESSION, options = optionsOf("")))
    }

    private fun trendOf(
        x: Field,
        y: Field,
        options: String,
    ): List<Field> = listOf(frameOf(x, y)).after(REGRESSION, options = optionsOf(options)).last().fields

    private fun optionsOf(options: String): String =
        """{"xFieldName": "time", "yFieldName": "value"${if (options.isEmpty()) "" else ", $options"}}"""

    private fun assertValues(
        expected: List<Double>,
        field: Field,
        delta: Double,
    ) {
        assertEquals(expected.size, field.column.size)
        expected.zip(field.column.numbers()).forEach { (value, actual) -> assertEquals(value, actual!!, delta) }
    }

    private companion object {
        const val REGRESSION = "regression"
    }
}
