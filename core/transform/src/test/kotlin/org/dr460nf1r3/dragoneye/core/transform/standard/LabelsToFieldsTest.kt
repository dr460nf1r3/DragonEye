package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.after
import org.dr460nf1r3.dragoneye.core.transform.frameOf
import org.dr460nf1r3.dragoneye.core.transform.labeled
import org.dr460nf1r3.dragoneye.core.transform.numbers
import org.dr460nf1r3.dragoneye.core.transform.shownAs
import org.dr460nf1r3.dragoneye.core.transform.texts
import org.dr460nf1r3.dragoneye.core.transform.times
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Ported from packages/grafana-data/src/transformations/transformers/labelsToFields.test.ts of Grafana 13.4.0
 * (Apache-2.0).
 */
class LabelsToFieldsTest {
    private val time = times("time", 1000, 2000)
    private val several =
        frameOf(
            time,
            numbers("a", 1, 3).labeled("foo" to "thing", "bar" to "a", "zaz" to "xyz"),
            numbers("b", 2, 4).labeled("foo" to "thing", "bar" to "b"),
            refId = "the-ref-id",
        )

    @Test
    fun `each label becomes a column of each frame`() {
        val inside = frameOf(time, numbers("temp", 1, 2).labeled("location" to "inside", "feelsLike" to "ok"))
        val outside = frameOf(time, numbers("temp", -1, 0).labeled("location" to "outside"), refId = "B")

        val expected =
            listOf(
                frameOf(
                    time,
                    numbers("temp", 1, 2),
                    texts("location", "inside", "inside"),
                    texts("feelsLike", "ok", "ok"),
                ),
                frameOf(time, numbers("temp", -1, 0), texts("location", "outside", "outside"), refId = "B"),
            )
        assertEquals(expected, listOf(inside, outside).after("labelsToFields"))
    }

    @Test
    fun `a label can give the name of the value field`() {
        val value = numbers("Value", 1, 2).labeled("location" to "inside", "name" to "Request").shownAs("Custom1")
        val frame = frameOf(time, value.copy(displayName = "Custom2"))

        val expected = listOf(time, numbers("Request", 1, 2), texts("location", "inside", "inside"))
        assertEquals(
            expected,
            fieldsOf(listOf(frame).after(id = "labelsToFields", options = """{"valueLabel": "name"}""")),
        )
    }

    @Test
    fun `different values of a label give a column each`() {
        val expected =
            listOf(
                time,
                numbers("a", 1, 3),
                numbers("b", 2, 4),
                texts("foo", "thing", "thing"),
                texts("bar", "a", "a"),
                texts("bar", "b", "b"),
                texts("zaz", "xyz", "xyz"),
            )

        assertEquals(
            expected,
            fieldsOf(listOf(several).after(id = "labelsToFields", options = """{"keepLabels": []}""")),
        )
        val kept =
            listOf(several).after(id = "labelsToFields", options = """{"keepLabels": ["zaz"], "valueLabel": "bar"}""")
        assertEquals(expected.take(3) + expected.last(), fieldsOf(kept))
    }

    @Test
    fun `labels become the rows of a table for each field`() {
        val first =
            frameOf(
                texts("label", "foo", "bar", "zaz"),
                texts("value", "thing", "a", "xyz"),
                name = """a {bar="a", foo="thing", zaz="xyz"}""",
                refId = "the-ref-id",
            )
        val second =
            frameOf(
                texts("label", "foo", "bar"),
                texts("value", "thing", "b"),
                name = """b {bar="b", foo="thing"}""",
                refId = "the-ref-id",
            )

        assertEquals(
            listOf(first, second),
            listOf(several).after(id = "labelsToFields", options = """{"mode": "rows"}"""),
        )
    }

    @Test
    fun `the table has only the labels of the options`() {
        val tables =
            listOf(several).after(id = "labelsToFields", options = """{"mode": "rows", "keepLabels": ["zaz", "bar"]}""")

        val expected =
            listOf(
                listOf(texts("label", "zaz", "bar"), texts("value", "xyz", "a")),
                listOf(texts("label", "zaz", "bar"), texts("value", null, "b")),
            )
        assertEquals(expected, tables.map { it.fields })
    }

    private fun fieldsOf(frames: List<Frame>): List<Field> = frames.single().fields
}
