package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.after
import org.dr460nf1r3.dragoneye.core.transform.fieldOf
import org.dr460nf1r3.dragoneye.core.transform.frameOf
import org.dr460nf1r3.dragoneye.core.transform.labeled
import org.dr460nf1r3.dragoneye.core.transform.numbers
import org.dr460nf1r3.dragoneye.core.transform.shownAs
import org.dr460nf1r3.dragoneye.core.transform.texts
import org.dr460nf1r3.dragoneye.core.transform.times
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Ported from packages/grafana-data/src/transformations/transformers/filterByValue.test.ts,
 * filterByValue.matchers.test.ts and filterByValue.scoped.test.ts of Grafana 13.4.0 (Apache-2.0).
 */
class FilterByValueTest {
    private val frame =
        frameOf(
            texts("Name", "item10", "item2", "item2", "other", "missing"),
            numbers("Value", 10, 2, 3, -1, null),
            times("Time", 1000, 1000, 1000, 2000, 3000),
        )
    private val filtered =
        frameOf(texts("Name", "item10", "item2"), numbers("Value", 10, 3), times("Time", 1000, 1000))
    private val series =
        listOf(
            frameOf(times("time", 1000, 2000, 3000), numbers("value", 1, 0, 1), name = "A"),
            frameOf(times("time", 5000, 6000, 7000), numbers("value", 0, 1, 1), name = "B"),
        )
    private val parent =
        frameOf(texts("Parent", "one", "two"), fieldOf("Children", Column.Nested(listOf(listOf(frame), listOf(frame)))))

    @Test
    fun `keeps or removes the rows of the filter`() {
        assertEquals(listOf(filtered), listOf(frame).filteredBy(options(SET)))
        val removed = listOf(frame).filteredBy(options(filters = SET, others = """"type": "exclude"""")).single()

        assertEquals(numbers("Value", 2, -1, null), removed.fields[1])
        assertEquals(listOf(frame), listOf(frame).filteredBy("{}"))
    }

    @Test
    fun `all or any of the filters must pass`() {
        val large = filter(name = "Value", id = "greater", options = """"value": 2""")
        val named = filter(name = "Name", id = "equal", options = """"value": "item2"""")
        val cases =
            mapOf("" to listOf(10, 2, 3), """"match": "any"""" to listOf(10, 2, 3), """"match": "all"""" to listOf(3))

        cases.forEach { (match, expected) ->
            val found = listOf(frame).filteredBy(options(filters = "$large, $named", others = match)).single()
            assertEquals(match, numbers("Value", *expected.toTypedArray()), found.fields[1])
        }
    }

    @Test
    fun `a filter for the field of one frame does not change the other`() {
        val first = filter(name = "A value", id = "equal", options = """"value": 0""")
        val both = """$first, ${filter(name = "B value", id = "equal", options = """"value": 0""")}"""
        val exclude = """"type": "exclude""""

        val one = listOf(numbers("value", 1, 1), numbers("value", 0, 1, 1))
        assertEquals(one, series.filteredBy(options(filters = first, others = exclude)).map { it.fields[1] })
        val each = listOf(numbers("value", 1, 1), numbers("value", 1, 1))
        assertEquals(each, series.filteredBy(options(filters = both, others = exclude)).map { it.fields[1] })
        assertEquals(listOf(1, 0), series.filteredBy(options(first)).map { it.fields[1].column.size })
    }

    @Test
    fun `the options can ignore a filter for a missing field`() {
        val gone = filter(name = "Gone", id = "inSet", options = """"values": [10, 3]""")

        listOf("include", "exclude").forEach { type ->
            val ignored = options(filters = gone, others = """"type": "$type", "missingField": "ignore"""")
            assertEquals(type, listOf(frame), listOf(frame).filteredBy(ignored))
        }
        val others = options(filters = "$gone, $SET", others = """"match": "all", "missingField": "ignore"""")
        assertEquals(listOf(filtered), listOf(frame).filteredBy(others))
    }

    @Test
    fun `the name of the source and the labels find a field first`() {
        val data =
            frameOf(
                numbers("Value", 1, 2, 3).labeled("region" to "east").shownAs("Latency"),
                numbers("Value", 30, 10, 20).labeled("region" to "west").shownAs("Latency"),
            )
        val west =
            """
            {"fieldName": "Latency", "field": {"name": "Value", "labels": {"region": "west"}},
                            "config": {"id": "inSet", "options": {"values": [30, 20, 1]}}}
            """.trimIndent()

        val found = listOf(data).filteredBy(options(west)).single()
        assertEquals(numbers("Value", 1, 3).column, found.fields[0].column)
    }

    @Test
    fun `a target chooses one frame`() {
        val target = """"target": {"frameKey": "x", "frameIndex": 1, "refId": "A"}"""

        assertEquals(listOf(frame, filtered), listOf(frame, frame).filteredBy(options(filters = SET, others = target)))
        val other = listOf(frame, frame.copy(refId = "B"))
        assertEquals(other, other.filteredBy(options(filters = SET, others = target)))
    }

    @Test
    fun `a target chooses the frames in one row until the row changes`() {
        val target = """"target": {"frameKey": "x", "parentIndex": 0, "parentKey": "[\"one\"]"}"""
        val expected = listOf(listOf(filtered), listOf(frame))

        assertEquals(expected, childrenOf(listOf(parent).filteredBy(options(filters = SET, others = target)).single()))
        val refreshed = parent.copy(fields = listOf(texts("Parent", "new", "two"), parent.fields[1]))
        assertEquals(listOf(refreshed), listOf(refreshed).filteredBy(options(filters = SET, others = target)))
        val short = parent.copy(fields = listOf(texts("Parent"), fieldOf("Children", Column.Nested(emptyList()))))
        assertEquals(listOf(short), listOf(short).filteredBy(options(filters = SET, others = target)))
    }

    @Test
    fun `removes a row together with its frames`() {
        val rows = options(filter(name = "Parent", id = "inSet", options = """"values": ["two"]"""))

        assertEquals(listOf(listOf(frame)), childrenOf(listOf(parent).filteredBy(rows).single()))
    }

    @Test
    fun `the identity of a row has the form of JSON`() {
        val row =
            frameOf(texts("t", "a\"b"), numbers("n", 1), numbers("x", 1.5), numbers("m", null), times("time", 5))

        assertEquals("""["a\"b",1,1.5,null,5]""", rowIdentity(row, 0))
    }

    private fun List<Frame>.filteredBy(options: String) = after(id = "filterByValue", options = options)

    private fun childrenOf(frame: Frame) = (frame.fields[1].column as Column.Nested).values

    private companion object {
        val SET = filter(name = "Value", id = "inSet", options = """"values": [10, 3]""")

        fun filter(
            name: String,
            id: String,
            options: String,
        ) = """{"fieldName": "$name", "config": {"id": "$id", "options": {$options}}}"""

        fun options(
            filters: String,
            others: String = "",
        ) = """{"filters": [$filters]${if (others.isEmpty()) "" else ", $others"}}"""
    }
}
