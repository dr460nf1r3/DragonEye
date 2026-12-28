package org.dr460nf1r3.dragoneye.core.transform.feature

import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.transform.after
import org.dr460nf1r3.dragoneye.core.transform.flags
import org.dr460nf1r3.dragoneye.core.transform.frameOf
import org.dr460nf1r3.dragoneye.core.transform.numbers
import org.dr460nf1r3.dragoneye.core.transform.problemOf
import org.dr460nf1r3.dragoneye.core.transform.texts
import org.dr460nf1r3.dragoneye.core.transform.times
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * What the fields of the parts are.
 *
 * Some cases are ported from public/app/features/transformers/extractFields/extractFields.test.ts and
 * public/app/features/transformers/extractFields/fieldExtractor.test.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
class ExtractFieldsTest {
    private val time = times("Time", 1_669_638_911_691)
    private val json =
        texts("JSON", """{"object": {"nestedArray": [1, 2, 3, 4], "nestedString": "Hallo World"}, "a.b": 5}""")

    @Test
    fun `the first value of a field decides its type`() {
        val lines =
            texts(
                "line",
                """{"a":"148.1673","av":41941752,"up":true,"mixed":null}""",
                """{"a":"148.1672","av":41938849,"up":false,"mixed":1}""",
                """{"a":"148.1671","av":41931260,"up":null,"mixed":"none"}""",
            )

        val expected =
            listOf(
                texts("a", "148.1673", "148.1672", "148.1671"),
                numbers("av", 41_941_752, 41_938_849, 41_931_260),
                flags("up", listOf(true, false, null)),
                texts("mixed", null, "1", "none"),
            )
        assertEquals(expected, extracted(lines, options = """"source": "line", "replace": true"""))
    }

    @Test
    fun `takes the values at the paths`() {
        val paths =
            """
            [{"path": "object.nestedArray[0]"}, {"path": "object['nestedString']", "alias": "text"},
                        {"path": "a.b"}, {"path": ""}]
            """.trimIndent()

        assertEquals(
            listOf(numbers("object.nestedArray[0]", 1), texts("text", "Hallo World"), numbers("a.b", 5)),
            extracted(time, json, options = """$REPLACED, "jsonPaths": $paths"""),
        )
    }

    @Test
    fun `keeps the time next to the new fields`() {
        val fields =
            extracted(
                time,
                json,
                options = """$REPLACED, "keepTime": true, "jsonPaths": [{"path": "object.nestedArray[2]"}]""",
            )

        assertEquals(listOf(time, numbers("object.nestedArray[2]", 3)), fields)
    }

    @Test
    fun `a path without a value says so`() {
        val paths = """[{"path": "object.nestedString"}, {"path": "invalid.path"}, {"path": "object.nestedArray[4]"}]"""

        assertEquals(
            listOf(
                texts("object.nestedString", "Hallo World"),
                texts("invalid.path", "Not Found"),
                texts("object.nestedArray[4]", "Not Found"),
            ),
            extracted(json, options = """$REPLACED, "jsonPaths": $paths"""),
        )
    }

    @Test
    fun `a row without a value has no fields`() {
        val times = times("Time", 1, 2)
        val line = texts("line", """{"foo":"bar"}""", null)

        assertEquals(listOf(times, line, texts("foo", "bar", null)), extracted(times, line))
    }

    @Test
    fun `each row can have other fields`() {
        val line = texts("line", """{"foo":"bar"}""", """{"baz":"bar"}""")

        assertEquals(listOf(line, texts("foo", "bar", null), texts("baz", null, "bar")), extracted(line))
    }

    @Test
    fun `a new field has a name of its own`() {
        val cases =
            mapOf(
                """{"line":"a"}""" to listOf("line", "id", "line 1"),
                """{"bar":"a"}""" to listOf("line", "id", "bar"),
                """{"line":"a","line 1":"b"}""" to listOf("line", "id", "line 1", "line 1 1"),
                """{"id":"abc","level":"warn"}""" to listOf("line", "id", "id 1", "level"),
            )

        cases.forEach { (text, names) ->
            assertEquals(text, names, extracted(texts("line", text), texts("id", "original")).map { it.name })
        }
    }

    @Test
    fun `a replaced field gives its name away, but the time does not`() {
        val line = texts("line", """{"Time":"a","id":"abc"}""")
        val fields = arrayOf(line, texts("id", "original"), times("Time", 1))

        assertEquals(
            listOf("Time", "id"),
            extracted(*fields, options = """"source": "line", "replace": true""").map { it.name },
        )
        assertEquals(
            listOf("Time", "Time 1", "id"),
            extracted(*fields, options = """"source": "line", "replace": true, "keepTime": true""").map {
                it.name
            },
        )
    }

    @Test
    fun `a frame without the source stays as it is`() {
        val input = listOf(frameOf(numbers("Value", 1)))

        assertEquals(input, input.after(EXTRACT))
        assertEquals(input, input.after(EXTRACT, options = """{"source": "line"}"""))
        assertEquals(
            "unknown extractor",
            input.problemOf(EXTRACT, options = """{"source": "Value", "format": "xml"}"""),
        )
    }

    private fun extracted(
        vararg fields: Field,
        options: String = """"source": "line"""",
    ): List<Field> = listOf(frameOf(*fields)).after(EXTRACT, options = "{$options}").single().fields

    private companion object {
        const val EXTRACT = "extractFields"
        const val REPLACED = """"source": "JSON", "format": "json", "replace": true"""
    }
}
