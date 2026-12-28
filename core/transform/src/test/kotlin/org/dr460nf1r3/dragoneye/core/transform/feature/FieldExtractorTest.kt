package org.dr460nf1r3.dragoneye.core.transform.feature

import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.transform.after
import org.dr460nf1r3.dragoneye.core.transform.flags
import org.dr460nf1r3.dragoneye.core.transform.frameOf
import org.dr460nf1r3.dragoneye.core.transform.numbers
import org.dr460nf1r3.dragoneye.core.transform.texts
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * How each format finds the parts.
 *
 * Some cases are ported from public/app/features/transformers/extractFields/fieldExtractor.test.ts of
 * Grafana 13.4.0 (AGPL-3.0-only).
 */
class FieldExtractorTest {
    @Test
    fun `reads JSON`() {
        val fields =
            extracted("json", text = """{"a":"148.1672","av":41923755,"c":148.25,"d":true,"e":null,"f":{"g":[1]}}""")

        val expected =
            listOf(
                texts("a", "148.1672"),
                numbers("av", 41_923_755),
                numbers("c", 148.25),
                flags("d", listOf(true)),
                texts("e", null),
                texts("f", """{"g":[1]}"""),
            )
        assertEquals(expected, fields)
    }

    @Test
    fun `text that is not JSON has no fields`() {
        listOf("""{"a": b}""", "level=info", "{", "", "[1").forEach { text ->
            assertEquals(text, emptyList<Field>(), extracted("json", text = text))
        }
        assertEquals(emptyList<Field>(), extracted("json", text = "[".repeat(5000) + "]".repeat(5000)))
    }

    @Test
    fun `reads keys and values`() {
        val start = """a="1",   "b"='2',c=3  x:y ;""" + "\r\n"
        val first = mapOf("a" to "1", "b" to "2", "c" to "3", "x" to "y")
        val cases =
            mapOf(
                start + """z="d and 4"""" to first + ("z" to "d and 4"),
                start + """z="dbl_quotes=\"Double Quotes\" sgl_quotes='Single Quotes'"""" to
                    first + ("z" to """dbl_quotes="Double Quotes" sgl_quotes='Single Quotes'"""),
                start + """z="This is; testing& validating, 1=:2"""" to
                    first + ("z" to "This is; testing& validating, 1=:2"),
                """a=, "b"='2',c=3  x: """ to mapOf("a" to "", "b" to "2", "c" to "3", "x" to ""),
                start + """z="7"""" to first + ("z" to "7"),
                """a=1\,2 b=3""" to mapOf("a" to "1,2", "b" to "3"),
                "a=b&c=d&x=123" to mapOf("a" to "b", "c" to "d", "x" to "123"),
                """{foo="bar", baz="42"}""" to mapOf("foo" to "bar", "baz" to "42"),
                "ready a=1 done" to mapOf("ready" to "", "a" to "1", "done" to ""),
            )

        cases.forEach { (text, expected) ->
            assertEquals(text, expected.map { (name, value) -> texts(name, value) }, extracted("kvp", text = text))
        }
    }

    @Test
    fun `the automatic format reads JSON or else keys and values`() {
        assertEquals(listOf(numbers("a", 1)), extracted("auto", text = """{"a": 1}"""))
        assertEquals(listOf(texts("a", "1")), extracted("auto", text = "a=1"))
    }

    @Test
    fun `reads the named groups of a regular expression`() {
        val regex = """/^(?<Field_A>\\w+)[^\\w]+(?<FieldB>\\w+)( (?<C>x))?$/"""

        assertEquals(
            listOf(texts("Field_A", "abc"), texts("FieldB", "re30z"), texts("C", null)),
            extracted("regexp", text = "abc - re30z", """, "regExp": "$regex""""),
        )
        assertEquals(emptyList<Field>(), extracted("regexp", text = "?", """, "regExp": "$regex""""))
        assertEquals(
            listOf(texts("a", "x")),
            extracted("regexp", text = "(xx", """, "regExp": "/\\(?(?<a>x)\\k<a>/""""),
        )
    }

    @Test
    fun `a regular expression that cannot be used takes the whole text`() {
        listOf("", """, "regExp": "/[/"""", """, "regExp": "(?<a>x)"""").forEach { regex ->
            assertEquals(regex, listOf(texts("NewField", "x y")), extracted("regexp", text = "x y", regex))
        }
        assertEquals(emptyList<Field>(), extracted("regexp", text = "x", """, "regExp": "/(?<a>x)/g""""))
    }

    @Test
    fun `splits at a delimiter without the space around it`() {
        assertEquals(listOf("a", "b", "c").map { numbers(it, 1) }, extracted("delimiter", text = "a,b,c"))
        assertEquals(listOf("a", "b", "c", "d").map { numbers(it, 1) }, extracted("delimiter", text = " a, b,c, d "))
        assertEquals(
            listOf("a", "b").map { numbers(it, 1) },
            extracted("delimiter", text = "a | b", """, "delimiter": "|""""),
        )
        assertEquals(listOf("2", "10", "a").map { numbers(it, 1) }, extracted("delimiter", text = "10,a,2"))
    }

    private fun extracted(
        format: String,
        text: String,
        options: String = "",
    ): List<Field> =
        listOf(frameOf(texts("line", text)))
            .after("extractFields", options = """{"source": "line", "replace": true, "format": "$format"$options}""")
            .single()
            .fields
}
