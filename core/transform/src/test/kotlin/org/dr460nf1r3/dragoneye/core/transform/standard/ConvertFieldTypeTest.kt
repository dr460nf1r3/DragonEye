package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.transform.after
import org.dr460nf1r3.dragoneye.core.transform.flags
import org.dr460nf1r3.dragoneye.core.transform.frameOf
import org.dr460nf1r3.dragoneye.core.transform.numbers
import org.dr460nf1r3.dragoneye.core.transform.texts
import org.dr460nf1r3.dragoneye.core.transform.times
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Every type except time, which has its own test. Ported from
 * packages/grafana-data/src/transformations/transformers/convertFieldType.test.ts of Grafana 13.4.0 (Apache-2.0).
 */
class ConvertFieldTypeTest {
    @Test
    fun `a text becomes a number, or nothing if it is not one`() {
        val converted =
            listOf("10", "1asd2", "1,000,000", " 14 ", "", null, "-1.5e3", "Infinity", "NaN", "1f", " ", ".5")

        val numbers = numbers("v", 10, null, 1_000_000, 14, null, null, -1500, null, null, null, 0, 0.5)
        assertEquals(numbers, texts("v", *converted.toTypedArray()).convertedTo("number"))
    }

    @Test
    fun `each type becomes a number`() {
        assertEquals(numbers("v", 1, 0, null), flags("v", listOf(true, false, null)).convertedTo("number"))
        assertEquals(numbers("v", 5000, null), times("v", 5000, null).convertedTo("number"))
        assertEquals(numbers("v", 1, null, null), numbers("v", 1, Double.NaN, null).convertedTo("number"))
    }

    @Test
    fun `each type becomes a yes or a no`() {
        assertEquals(
            flags("v", listOf(true, false, true, false, false)),
            numbers("v", -100, 0, 1, null, Double.NaN).convertedTo("boolean"),
        )
        assertEquals(
            flags("v", listOf(true, true, false, false)),
            texts("v", "false", "0", "", null).convertedTo("boolean"),
        )
        assertEquals(flags("v", listOf(true, false, false)), times("v", 1, 0, null).convertedTo("boolean"))
        assertEquals(
            flags("v", listOf(true, false, false)),
            flags("v", listOf(true, false, null)).convertedTo("boolean"),
        )
    }

    @Test
    fun `each type becomes a text`() {
        assertEquals(
            texts("v", "-100", "0", "0.5", "null", "NaN"),
            numbers("v", -100, 0, 0.5, null, Double.NaN).convertedTo("string"),
        )
        assertEquals(texts("v", "true", "null"), flags("v", listOf(true, null)).convertedTo("string"))
        assertEquals(
            texts("v", """"say \"hi\""""", """{"a": 1}""", "null"),
            texts("v", """say "hi"""", """{"a": 1}""", null).convertedTo("string"),
        )
    }

    @Test
    fun `a time becomes a text with a format`() {
        val time = times("v", 1_626_674_400_000, 1_627_884_000_000, null)

        assertEquals(
            texts("v", "2021-07", "2021-08", "Invalid date"),
            time.convertedTo("string", more = """"dateFormat": "YYYY-MM""""),
        )
        assertEquals(
            texts("v", "2021-07-19T00:00:00-06:00", "2021-08-02T00:00:00-06:00", "Invalid date"),
            time.convertedTo("string"),
        )
        assertEquals(
            texts("v", "2021-07-19T06:00:00Z", "2021-08-02T06:00:00Z", "Invalid date"),
            time.convertedTo("string", more = """"timezone": "utc""""),
        )
    }

    @Test
    fun `a list becomes a text with its own separator`() {
        val lists = texts("v", """["a", "b", 2]""", """["d", null, "f"]""", "regular", null)

        assertEquals(
            texts("v", "a&b&2", "d&&f", "\"regular\"", "null"),
            lists.convertedTo("string", more = """"joinWith": "&""""),
        )
    }

    @Test
    fun `a text with JSON becomes its value`() {
        val objects = """{ "neg": -100, "zero": 0.0, "null": null, "array": [0, 1.50], "nested": { "a": "b" } }"""
        val broken = listOf("abcd", "{ invalidJson }", "[unclosed array", "[bare]", "", null)

        assertEquals(
            texts(
                "v",
                """{"neg":-100,"zero":0,"null":null,"array":[0,1.5],"nested":{"a":"b"}}""",
                "[true]",
                "text",
                "1",
            ),
            texts("v", objects, "[true]", "\"text\"", "1").convertedTo("other"),
        )
        assertEquals(
            texts("v", *arrayOfNulls(broken.size)),
            texts("v", *broken.toTypedArray()).convertedTo("other"),
        )
        assertEquals(texts("v", "-1", "1", null), numbers("v", -1, 1, null).convertedTo("other"))
    }

    @Test
    fun `an enumeration keeps the values that it has`() {
        val states = texts("v", "up", "down", "gone", null)

        assertEquals(
            texts("v", "up", "down", null, null),
            states.convertedTo("enum", more = """"enumConfig": {"text": ["down", "up"]}"""),
        )
        assertEquals(states, states.convertedTo("enum"))
    }

    @Test
    fun `converts several fields and leaves the others`() {
        val frame = frameOf(numbers("A", 1), texts("date", "2021-07-19 00:00:00.000"), texts("nums", "10"))
        val conversions =
            """
            {"conversions": [
              {"targetField": "nums", "destinationType": "number"},
              {"targetField": "date", "destinationType": "time"},
              {"targetField": "A"},
              {"destinationType": "string"}
            ]}
            """.trimIndent()

        val expected = frameOf(numbers("A", 1), times("date", 1_626_674_400_000), numbers("nums", 10))
        assertEquals(listOf(expected), listOf(frame).after("convertFieldType", options = conversions, zones = EASTER))
        assertEquals(listOf(frame), listOf(frame).after("convertFieldType"))
    }

    private fun Field.convertedTo(
        type: String,
        more: String = """"dateFormat": null""",
    ): Field = convertedTo(type, more = more, zones = EASTER)
}
