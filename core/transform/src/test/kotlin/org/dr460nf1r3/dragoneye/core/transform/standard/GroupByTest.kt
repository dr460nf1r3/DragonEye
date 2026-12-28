package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.after
import org.dr460nf1r3.dragoneye.core.transform.flags
import org.dr460nf1r3.dragoneye.core.transform.frameOf
import org.dr460nf1r3.dragoneye.core.transform.labeled
import org.dr460nf1r3.dragoneye.core.transform.numbers
import org.dr460nf1r3.dragoneye.core.transform.shownAs
import org.dr460nf1r3.dragoneye.core.transform.texts
import org.dr460nf1r3.dragoneye.core.transform.times
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Ported from packages/grafana-data/src/transformations/transformers/groupBy.test.ts of Grafana 13.4.0
 * (Apache-2.0).
 */
class GroupByTest {
    private val message = texts("message", "one", "two", "two", "three", "three", "three")
    private val frame =
        frameOf(
            times("time", 3000, 4000, 5000, 6000, 7000, 8000),
            message,
            numbers("values", 1, 2, 2, 3, 3, 3),
            name = "A",
        )
    private val groups = texts("message", "one", "two", "three")

    @Test
    fun `without a group the data stays as it is`() {
        assertEquals(
            listOf(frame),
            listOf(frame).after(id = "groupBy", options = rules("message" to """"aggregate", "count"""")),
        )
    }

    @Test
    fun `gives a row for each group without the name of the frame`() {
        val grouped = listOf(frame).after(id = "groupBy", options = rules("message" to """"groupby""""))

        assertEquals(listOf(Frame("A", null, listOf(groups))), grouped)
    }

    @Test
    fun `calculates each group and keeps the type of a time`() {
        val options =
            rules(
                "message" to """"groupby"""",
                "time" to """"aggregate", "count", "last"""",
                "values" to """"aggregate", "sum"""",
            )

        val expected =
            listOf(
                groups,
                numbers("time (count)", 1, 2, 3),
                times("time (last)", 3000, 5000, 8000),
                numbers("values (sum)", 1, 4, 9),
            )
        assertEquals(expected, fieldsAfter(frame, options))
    }

    @Test
    fun `calculates each frame of its own and leaves out one without the group`() {
        val other = frameOf(message, numbers("values", 0, 2, 5, 3, 3, 2), refId = "B")
        val options = rules("message" to """"groupby"""", "values" to """"aggregate", "sum"""")

        val expected =
            listOf(
                Frame("A", null, listOf(groups, numbers("values (sum)", 1, 4, 9))),
                Frame("B", null, listOf(groups, numbers("values (sum)", 0, 7, 8))),
            )
        assertEquals(expected, listOf(frame, frameOf(numbers("x", 1)), other).after("groupBy", options))
    }

    @Test
    fun `keeps the order in which the groups appear`() {
        val codes =
            frameOf(texts("message", "500", "404", "404", "one", "200", "one"), numbers("values", 1, 2, 2, 3, 4, 3))
        val options = rules("message" to """"groupby"""", "values" to """"aggregate", "sum"""")

        val expected = listOf(texts("message", "500", "404", "one", "200"), numbers("values (sum)", 1, 4, 6, 4))
        assertEquals(expected, fieldsAfter(codes, options))
    }

    @Test
    fun `an empty frame gives no groups`() {
        val series = frameOf(times("Time", 1, 2, 1, 2), numbers("Value", 1, 2, 3, 4), name = "Series1")
        val empty = frameOf(times("Time"), numbers("Value"), name = "Series2")
        val options = rules("Time" to """"groupby"""", "Value" to """"aggregate", "sum"""")

        val expected =
            listOf(
                listOf(times("Time", 1, 2), numbers("Value (sum)", 4, 6)),
                listOf(times("Time"), numbers("Value (sum)")),
            )
        assertEquals(expected, listOf(series, empty).after("groupBy", options).map { it.fields })
    }

    @Test
    fun `finds a field by its own name and names the result after the shown one`() {
        val groupField = texts("raw-group", "GroupA", "GroupA", "GroupB").shownAs("display-group").labeled("a" to "b")
        val shown = frameOf(groupField, texts("raw-agg", "a", "b", "c").shownAs("display-agg"))
        val options = rules("raw-agg" to """"aggregate", "count"""", "raw-group" to """"groupby"""")

        val expected =
            listOf(
                texts("raw-group", "GroupA", "GroupB").shownAs("display-group"),
                numbers("display-agg (count)", 2, 1),
            )
        assertEquals(expected, fieldsAfter(shown, options))
    }

    @Test
    fun `a field needs an operation, and a group can only count`() {
        val cases =
            mapOf(
                """null, "sum"""" to emptyList(),
                """"aggregate"""" to emptyList(),
                """"aggregate", "sum", "count"""" to listOf("values (sum)", "values (count)"),
                """"groupby", "count"""" to listOf("values", "values (count)"),
                """"groupby", "sum"""" to listOf("values"),
                """"groupby", "sum", "count"""" to listOf("values"),
            )

        cases.forEach { (rule, expected) ->
            val fields = fieldsAfter(frame, rules("message" to """"groupby"""", "values" to rule))
            assertEquals(rule, listOf("message") + expected, fields.map(Field::name))
        }
    }

    @Test
    fun `a missing value and an empty text are one group`() {
        val gaps = frameOf(texts("message", "", null, "a"), numbers("values", 1, 2, 3))
        val options = rules("message" to """"groupby", "count"""")

        assertEquals(listOf(texts("message", "", "a"), numbers("message (count)", 1, 1)), fieldsAfter(gaps, options))
    }

    @Test
    fun `the calculation gives the type of the result`() {
        val options =
            rules(
                "message" to """"groupby"""",
                "time" to """"aggregate", "range"""",
                "values" to """"aggregate", "allIsNull", "allValues", "unknown"""",
            )

        val expected =
            listOf(
                groups,
                numbers("time (range)", 0, 1000, 2000),
                flags("values (allIsNull)", listOf(false, false, false)),
                texts("values (allValues)", "1", "2, 2", "3, 3, 3"),
                numbers("values (unknown)", null, null, null),
            )
        assertEquals(expected, fieldsAfter(frame, options))
    }

    private fun fieldsAfter(
        frame: Frame,
        options: String,
    ): List<Field> = listOf(frame).after("groupBy", options).single().fields

    // The first part of a rule is the operation, and the others are the calculations.
    private fun rules(vararg rules: Pair<String, String>): String =
        rules.joinToString(prefix = """{"fields": {""", postfix = "}}") { (name, rule) ->
            val parts = rule.split(", ")
            """"$name": {"operation": ${parts.first()}, "aggregations": ${parts.drop(1)}}"""
        }
}
