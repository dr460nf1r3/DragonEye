package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.after
import org.dr460nf1r3.dragoneye.core.transform.frameOf
import org.dr460nf1r3.dragoneye.core.transform.numbers
import org.dr460nf1r3.dragoneye.core.transform.texts
import org.dr460nf1r3.dragoneye.core.transform.times
import org.junit.Assert.assertEquals
import org.junit.Test

private const val ID = "groupToNestedTable"

/**
 * Ported from packages/grafana-data/src/transformations/transformers/groupToNestedTable.test.ts of Grafana 13.4.0
 * (Apache-2.0).
 */
class GroupToNestedTableTest {
    private val frame =
        frameOf(
            times("time", 3000, 4000, 5000, 6000),
            texts("message", "one", "two", "two", "one"),
            numbers("values", 1, 2, 3, 4),
        )

    @Test
    fun `has a row for each group, and the other fields in a table of the row`() {
        val table = nested("""{"fields": {"message": {"operation": "groupby", "aggregations": []}}}""")

        assertEquals(texts("message", "one", "two"), table.fields.first())
        assertEquals(
            listOf(
                listOf(times("time", 3000, 6000), numbers("values", 1, 4)),
                listOf(times("time", 4000, 5000), numbers("values", 2, 3)),
            ),
            table.inner(),
        )
    }

    @Test
    fun `calculates a field, which then is not in the table of the row`() {
        val table =
            nested(
                """
                {"fields": {
                  "message": {"operation": "groupby"},
                  "values": {"operation": "aggregate", "aggregations": ["sum"]}
                }}
                """.trimIndent(),
            )

        assertEquals(listOf(texts("message", "one", "two"), numbers("values (sum)", 5, 5)), table.fields.dropLast(1))
        assertEquals(listOf(listOf("time"), listOf("time")), table.inner().map { it.map(Field::name) })
    }

    @Test
    fun `without a group the data stays as it is`() {
        assertEquals(listOf(frame), listOf(frame).after(ID))
        val calculated = """{"fields": {"values": {"operation": "aggregate", "aggregations": ["sum"]}}}"""
        assertEquals(listOf(frame), listOf(frame).after(ID, options = calculated))
    }

    @Test
    fun `leaves out a frame without the group`() {
        val other = frameOf(numbers("x", 1), refId = "B")

        val tables = listOf(other, frame).after(ID, options = """{"fields": {"message": {"operation": "groupby"}}}""")

        assertEquals(1, tables.size)
    }

    @Test
    fun `the first rule that matches a field wins`() {
        val table =
            nested(
                """
                {"fields": {}, "rules": [
                  {"matcher": {"id": "byType", "options": "string"}, "operation": "groupby", "aggregations": []},
                  {"matcher": {"id": "byName", "options": "values"}, "operation": "aggregate", "aggregations": ["max"]},
                  {"matcher": {"id": "byType", "options": "number"}, "operation": "aggregate", "aggregations": ["min"]}
                ]}
                """.trimIndent(),
            )

        assertEquals(numbers("values (max)", 4, 3), table.fields[1])
        assertEquals(3, table.fields.size)
    }

    @Test
    fun `a rule can keep the field in the table of the row`() {
        val kept = """"operation": "aggregate", "aggregations": ["sum"], "keepNestedField": true"""
        val empty = """"operation": "aggregate", "aggregations": []"""

        listOf(kept, empty).forEach { rule ->
            val table =
                nested(
                    """
                    {"rules": [
                      {"matcher": {"id": "byName", "options": "message"}, "operation": "groupby", "aggregations": []},
                      {"matcher": {"id": "byName", "options": "values"}, $rule}
                    ]}
                    """.trimIndent(),
                )
            assertEquals(rule, listOf("time", "values"), table.inner().first().map(Field::name))
        }
    }

    @Test
    fun `a group of all fields has tables without fields`() {
        val single = frameOf(texts("message", "one", "one"))
        val options = """{"fields": {"message": {"operation": "groupby"}}}"""

        assertEquals(listOf(emptyList<Field>()), listOf(single).after(ID, options = options).single().inner())
    }

    private fun nested(options: String): Frame = listOf(frame).after(ID, options = options).single()

    private fun Frame.inner(): List<List<Field>> =
        (fields.last().column as Column.Nested).values.map { requireNotNull(it).single().fields }
}
