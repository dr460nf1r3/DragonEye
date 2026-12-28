package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.flags
import org.dr460nf1r3.dragoneye.core.transform.frameOf
import org.dr460nf1r3.dragoneye.core.transform.numbers
import org.dr460nf1r3.dragoneye.core.transform.problemOf
import org.dr460nf1r3.dragoneye.core.transform.shownAs
import org.dr460nf1r3.dragoneye.core.transform.texts
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The options that all modes have, and the modes with only one calculation. Ported from
 * packages/grafana-data/src/transformations/transformers/calculateField.test.ts of Grafana 13.4.0 (Apache-2.0).
 */
class CalculateFieldTest {
    private val time = SERIES_BC.fields.first()

    @Test
    fun `adds the sum of each row and gives it a name`() {
        val joined = calculated(SERIES_A, SERIES_BC, options = """"alias": "The Total"""")

        val fields = SERIES_A.fields + SERIES_BC.fields.drop(1) + numbers("The Total", 6, 600).shownAs("The Total")
        assertEquals(listOf(fields), joined.map { it.fields })
    }

    @Test
    fun `a calculation can replace the other fields`() {
        val joined =
            calculated(SERIES_A, SERIES_BC, options = """"reduce": {"reducer": "mean"}, "replaceFields": true""")
        val named =
            calculated(
                SERIES_BC,
                options = """"reduce": {"include": ["B"], "reducer": "mean"}, "replaceFields": true""",
            )

        assertEquals(listOf(listOf(time, numbers("Mean", 2, 200))), joined.map { it.fields })
        assertEquals(listOf(listOf(time, numbers("Mean", 2, 200))), named.map { it.fields })
    }

    @Test
    fun `a table keeps no time and its frames stay apart`() {
        val options = """"timeSeries": false, "replaceFields": true"""

        assertEquals(
            listOf(listOf(numbers("Total", 1, 100)), listOf(numbers("Total", 5, 500))),
            calculated(SERIES_A, SERIES_BC, options = options).map { it.fields },
        )
    }

    @Test
    fun `a row can have a result that is not a number`() {
        val all = """"reduce": {"include": ["B", "C"], "reducer": "allValues"}, "replaceFields": true"""
        val last = """"reduce": {"include": ["D"], "reducer": "last"}, "replaceFields": true"""
        val zero = """"reduce": {"include": ["E"], "reducer": "allIsZero"}, "replaceFields": true"""

        assertEquals(
            listOf(time, texts("All values", "2, 3", "200, 300")),
            calculated(SERIES_BC, options = all).single().fields,
        )
        assertEquals(
            listOf(time, texts("Last", "first", "second")),
            calculated(SERIES_BC, options = last).single().fields,
        )
        assertEquals(
            listOf(time, flags("All Zeros", listOf(false, true))),
            calculated(SERIES_BC, options = zero).single().fields,
        )
    }

    @Test
    fun `a row can leave out or count its missing values`() {
        val gaps = frameOf(numbers("a", 4, null), numbers("b", null, null))
        val results =
            listOf("null", "connected", "null as zero").map { mode ->
                val options = """"reduce": {"reducer": "mean", "nullValueMode": "$mode"}, "replaceFields": true"""
                calculated(gaps, options = options).single().fields.single()
            }

        assertEquals(listOf(numbers("Mean", 4, null), numbers("Mean", 4, null), numbers("Mean", 2, 0)), results)
    }

    @Test
    fun `an unknown calculation is a problem`() {
        assertEquals(
            "Unknown reducer: magic",
            listOf(SERIES_A).problemOf("calculateField", options = """{"reduce": {"reducer": "magic"}}"""),
        )
        assertEquals(listOf(SERIES_A), calculated(SERIES_A, options = """"mode": "magic""""))
    }

    @Test
    fun `adds the number of the row`() {
        val replacing = """"mode": "index", "replaceFields": true"""
        val share = """"mode": "index", "alias": "Share", "index": {"asPercentile": true}"""

        assertEquals(listOf(numbers("Row", 0, 1)), calculated(SERIES_BC, options = replacing).single().fields)
        val added = calculated(SERIES_A, options = share).single().fields
        assertEquals(numbers("Share", 0, 0.5).run { copy(options = options.copy(unit = "percentunit")) }, added.last())
        assertEquals(SERIES_A.fields, added.dropLast(1))
    }

    @Test
    fun `calculates a cumulative total and mean`() {
        val frame = frameOf(numbers("x", 1, null, 2, 3))
        val sum = """"mode": "cumulativeFunctions", "cumulative": {"field": "x", "reducer": "sum"}"""
        val mean = """"mode": "cumulativeFunctions", "cumulative": {"reducer": "mean"}"""

        assertEquals(numbers("cumulative sum(x)", 1, 1, 3, 6), calculated(frame, options = sum).single().fields.last())
        assertEquals(
            numbers("cumulative mean", 1, 0.5, 1, 1.5),
            calculated(frame, options = mean).single().fields.last(),
        )
        assertEquals(
            "Add field from calculation transformation - Unsupported reducer: max",
            listOf(frame).problemOf(
                "calculateField",
                options = """{"mode": "cumulativeFunctions", "cumulative": {"reducer": "max"}}""",
            ),
        )
    }

    @Test
    fun `a frame without the field stays, or goes if the result replaces it`() {
        val options = """"mode": "cumulativeFunctions", "cumulative": {"field": "x"}"""

        assertEquals(listOf(SERIES_A), calculated(SERIES_A, options = options))
        assertEquals(emptyList<Frame>(), calculated(SERIES_A, options = """$options, "replaceFields": true"""))
    }
}
