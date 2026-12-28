package org.dr460nf1r3.dragoneye.core.transform.feature

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.after
import org.dr460nf1r3.dragoneye.core.transform.frameOf
import org.dr460nf1r3.dragoneye.core.transform.labeled
import org.dr460nf1r3.dragoneye.core.transform.numbers
import org.dr460nf1r3.dragoneye.core.transform.texts
import org.dr460nf1r3.dragoneye.core.transform.times
import org.junit.Assert.assertEquals
import org.junit.Test

private const val ID = "timeSeriesTable"

/**
 * Ported from public/app/features/transformers/timeSeriesTable/timeSeriesTableTransformer.test.ts of Grafana 13.4.0
 * (AGPL-3.0-only).
 */
class TimeSeriesTableTest {
    private val ab = series("A", "instance" to "A", "pod" to "B")
    private val ac = series("A", "instance" to "A", "pod" to "C")

    @Test
    fun `has a row for each series with its labels and the series itself`() {
        val table = listOf(ab, ac).after(ID).single()

        assertEquals(listOf(texts("instance", "A", "A"), texts("pod", "B", "C")), table.fields.take(2))
        assertEquals("Trend #A", table.fields.last().name)
        assertEquals(listOf(ab.fields, ac.fields), table.trends().map { it?.fields })
    }

    @Test
    fun `has a table for each query, after the frames without series`() {
        val first = frameOf(texts("foo", "value"), refId = "C")
        val unordered = frameOf(times("Time", 30, 20, 25), numbers("Value", 1, 2, 3), refId = "D")
        val other = series("B", "cluster" to "x")

        val tables = listOf(first, ab, other, unordered, ac).after(ID)

        assertEquals(listOf(first, unordered), tables.take(2))
        assertEquals(listOf("A", "B"), tables.drop(2).map { it.refId })
        val names = tables.drop(2).map { table -> table.fields.map { it.name } }
        assertEquals(listOf(listOf("instance", "pod", "Trend #A"), listOf("cluster", "Trend #B")), names)
    }

    @Test
    fun `the value is the last one, or the calculation of the query`() {
        val gap = frameOf(times("Time", 1, 2, 3), numbers("Value", 4, 2, null), refId = "A")
        val mean = gap.copy(refId = "B")

        val tables = listOf(gap, mean).after(ID, options = """{"B": {"stat": "mean", "inlineStat": true}}""")

        assertEquals(listOf(2.0, 3.0), tables.map { it.trends().single()?.value })
    }

    @Test
    fun `an empty series has no value`() {
        val empty = frameOf(times("Time"), numbers("Value"))

        assertEquals(
            listOf<Double?>(null),
            listOf(empty)
                .after(ID)
                .single()
                .trends()
                .map { it?.value },
        )
    }

    @Test
    fun `the query chooses the field with the times`() {
        val frame = frameOf(times("Time", 0, 50), times("Updated", 10, 100), numbers("Value", 2, 3))

        assertEquals("Time", timeOf(listOf(frame).after(ID)))
        val chosen = listOf(frame).after(ID, options = """{"A": {"timeField": "Updated"}}""")
        assertEquals("Updated", timeOf(chosen))
        val unknown = listOf(frame).after(ID, options = """{"A": {"timeField": "gone"}}""")
        assertEquals(listOf<Frame?>(null), unknown.single().trends())
    }

    @Test
    fun `the times are not always the first field`() {
        val frame = frameOf(numbers("Value", 2, 3), times("Time", 0, 50))

        assertEquals("Time", timeOf(listOf(frame).after(ID)))
    }

    @Test
    fun `a missing label is an empty text`() {
        val table = listOf(ab, series("A", "instance" to "B"), ac).after(ID).single()

        assertEquals(texts("pod", "B", "", "C"), table.fields[1])
    }

    private fun timeOf(tables: List<Frame>): String {
        val trend = requireNotNull(tables.single().trends().single())
        return trend.fields.first().name
    }

    private fun series(
        refId: String,
        vararg labels: Pair<String, String>,
    ) = frameOf(times("Time", 10, 20), numbers("Value", 1, 2).labeled(*labels), refId = refId)

    private fun Frame.trends(): List<Frame?> = (fields.last().column as Column.Nested).values.map { it?.single() }
}
