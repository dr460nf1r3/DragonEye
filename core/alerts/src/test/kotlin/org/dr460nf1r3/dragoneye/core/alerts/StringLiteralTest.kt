package org.dr460nf1r3.dragoneye.core.alerts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StringLiteralTest {
    @Test
    fun `reads each kind of quotes`() {
        assertEquals("a'b`c", textOfLiteral(""""a'b`c""""))
        assertEquals("""a"b""", textOfLiteral("""'a"b'"""))
        assertEquals("""a\d"'b""", textOfLiteral("""`a\d"'b`"""))
        assertEquals("a\nb", textOfLiteral("`a\nb`"))
        assertEquals("", textOfLiteral("''"))
    }

    @Test
    fun `reads each escape`() {
        val codes = textOfLiteral(""""\a\b\f\n\r\t\v\\\""""")?.map(Char::code)

        assertEquals(listOf(7, 8, 12, 10, 13, 9, 11, 92, 34), codes)
        assertEquals("'", textOfLiteral("""'\''"""))
        assertEquals("Aä€😀A", textOfLiteral(""""\x41\u00e4\u20AC\U0001F600\101""""))
    }

    /** `ä` has the bytes C3 and A4. */
    @Test
    fun `bytes next to each other are one character`() {
        assertEquals("ä|ä", textOfLiteral(""""\xc3\xa4|\303\244""""))
    }

    /** Prometheus does not join the two halves of a pair, as JSON does. */
    @Test
    fun `half of a pair is an unknown character`() {
        assertEquals("\uFFFD|\uFFFD\uFFFD", textOfLiteral(""""\ud800|\ud83d\ude00""""))
    }

    @Test
    fun `a string that Prometheus refuses has no text`() {
        listOf(
            "",
            "'",
            "abc",
            """"a""",
            """"a'""",
            """"a"b"""",
            "`a`b`",
            """
            "a
            b"
            """.trimIndent(),
            """"\q"""",
            """"\'"""",
            """'\"'""",
            """"\"""",
            """"\x4"""",
            """"\u12"""",
            """"\U00110000"""",
            """"\400"""",
            """"\xff"""",
        ).forEach { assertNull(it, textOfLiteral(it)) }
    }

    @Test
    fun `a text stays the same as a string`() {
        val text =
            """
            a"b\n
            '`{}
            """.trimIndent()

        assertEquals(text, textOfLiteral(literalOf(text)))
    }
}
