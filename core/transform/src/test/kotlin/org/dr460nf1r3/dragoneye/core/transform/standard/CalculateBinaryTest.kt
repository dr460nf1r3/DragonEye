package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.frameOf
import org.dr460nf1r3.dragoneye.core.transform.numbers
import org.dr460nf1r3.dragoneye.core.transform.shownAs
import org.dr460nf1r3.dragoneye.core.transform.texts
import org.dr460nf1r3.dragoneye.core.transform.times
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Each kind of a left and a right side. Ported from
 * packages/grafana-data/src/transformations/transformers/calculateField.test.ts of Grafana 13.4.0 (Apache-2.0).
 */
class CalculateBinaryTest {
    private val time = SERIES_BC.fields.first()

    @Test
    fun `calculates with two fields`() {
        assertEquals(listOf(listOf(time, numbers("B + C", 5, 500))), resultsOf(SERIES_BC, left = B, right = C))
        assertEquals(
            listOf(listOf(time, numbers("B - C", -1, -100))),
            resultsOf(SERIES_BC, left = named("B"), right = named("C"), operator = "-"),
        )
    }

    @Test
    fun `calculates with a field and a number`() {
        val expected = listOf(listOf(time, numbers("B / 2", 1, 100)))

        listOf("\"2\"", """{"fixed": "2"}""").forEach { two ->
            assertEquals(expected, resultsOf(SERIES_BC, left = B, right = two, operator = "/"))
        }
        assertEquals(
            listOf(listOf(time, numbers("10 * 5", 50, 50))),
            resultsOf(SERIES_BC, left = """{"fixed": "10"}""", right = """{"fixed": "5"}""", operator = "*"),
        )
    }

    @Test
    fun `a number that is also the name of a field is the field`() {
        val frame = frameOf(numbers("2", 7), numbers("B", 1))

        assertEquals(listOf(listOf(numbers("B + 2", 8))), resultsOf(frame, left = B, right = "\"2\""))
    }

    @Test
    fun `a yes is one and a no is zero`() {
        assertEquals(
            listOf(listOf(time, numbers("E * 1", 1, 0))),
            resultsOf(SERIES_BC, left = "\"E\"", right = "\"1\"", operator = "*"),
        )
    }

    @Test
    fun `several queries are joined only if both sides are fields`() {
        assertEquals(
            listOf(listOf(time, numbers("A + B", 3, 300))),
            resultsOf(SERIES_A, SERIES_BC, left = A, right = B),
        )
        assertEquals(
            listOf(listOf(time, numbers("A + 1336", 1337, 1436))),
            resultsOf(SERIES_A, SERIES_BC, left = A, right = "\"1336\""),
        )
        assertEquals(emptyList<List<Field>>(), resultsOf(SERIES_A, SERIES_BC, left = A, right = "\"Z\""))
    }

    @Test
    fun `calculates with each field of a type`() {
        val two = "\"2\""

        assertEquals(
            listOf(
                listOf(time, numbers("A + 2", 3, 102)),
                listOf(time, numbers("B + 2", 4, 202), numbers("C + 2", 5, 302)),
            ),
            resultsOf(SERIES_A, SERIES_BC, left = NUMBERS, right = two),
        )
        assertEquals(
            listOf(listOf(time, numbers("B + C", 5, 500), numbers("C + C", 6, 600))),
            resultsOf(SERIES_BC, left = NUMBERS, right = C),
        )
        assertEquals(
            listOf("TheTime", "B", "B + 2", "C", "C + 2", "D", "E"),
            calculated(SERIES_BC, options = binary(NUMBERS, right = two)).single().fields.map { it.name },
        )
        assertEquals(emptyList<List<Field>>(), resultsOf(frameOf(texts("D", "x")), left = NUMBERS, right = two))
        assertEquals(
            listOf(listOf(time, times("TheTime + 2", 1002, 2002))),
            resultsOf(SERIES_A, left = """{"matcher": {"id": "byType", "options": "time"}}""", right = two),
        )
    }

    @Test
    fun `a name replaces the calculated one`() {
        val options = binary(A, right = "\"10\"") + """, "alias": "Aye", "replaceFields": true"""

        assertEquals(
            listOf(time, numbers("Aye", 11, 110).shownAs("Aye")),
            calculated(SERIES_A, options = options).single().fields,
        )
    }

    @Test
    fun `a missing value gives no number`() {
        val frame = frameOf(numbers("A", null, 1), numbers("B", 2, 2))

        assertEquals(listOf(listOf(numbers("A + B", Double.NaN, 3))), resultsOf(frame, left = A, right = B))
    }

    private fun resultsOf(
        vararg frames: Frame,
        left: String,
        right: String,
        operator: String = "+",
    ) = calculated(*frames, options = binary(left, right, operator) + """, "replaceFields": true""").map { it.fields }

    private fun binary(
        left: String,
        right: String,
        operator: String = "+",
    ) = """"mode": "binary", "binary": {"left": $left, "operator": "$operator", "right": $right}"""

    private fun named(name: String) = """{"matcher": {"id": "byName", "options": "$name"}}"""

    private companion object {
        const val A = "\"A\""
        const val B = "\"B\""
        const val C = "\"C\""
        const val NUMBERS = """{"matcher": {"id": "byType", "options": "number"}}"""
    }
}
