package org.dr460nf1r3.dragoneye.core.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.text.Normalizer

class VisibleTextTest {
    @Test
    fun `the colours and the links of a terminal leave only their text`() {
        assertVisible(
            "\u001B[1;31mERROR\u001B[0m disk" to "ERROR disk",
            "\u009B31mERROR\u001B[K\u001B(B" to "ERROR",
            "\u001B]8;;https://example.org\u001B\\ticket\u001B]8;;\u0007" to "ticket",
        )
    }

    @Test
    fun `a character that nobody sees or that turns the text is visible as its number`() {
        assertVisible(
            "safe \u202Egpj.exe" to """safe \u202Egpj.exe""",
            "a\u0000b\u200B\u2069\uFEFF\u007F" to """a\u0000b\u200B\u2069\uFEFF\u007F""",
            "half \u001B[31" to """half \u001B[31""",
        )
    }

    /** The signs of the block for tags can write a whole sentence that only a machine reads. */
    @Test
    fun `each other sign that has no picture is visible as its number too`() {
        val signs =
            listOf(
                0x00AD,
                0x034F,
                0x115F,
                0x180E,
                0x2065,
                0x2069,
                0x3164,
                0xFFA0,
                0x2800,
                0xFFF0,
                0xFFF8,
                0xFFF9,
                0xE0001,
                0xE0041,
                0xE007F,
                0xE0100,
            )

        signs.forEach { sign ->
            val number = if (sign > 0xFFFF) "\\U%08X".format(sign) else "\\u%04X".format(sign)
            assertVisible("ad${String(Character.toChars(sign))}min" to "ad${number}min")
        }
    }

    @Test
    fun `a sign that joins two others is visible where it joins nothing`() {
        assertVisible(
            "ad\u200Dmin" to """ad\u200Dmin""",
            "\u200Cadmin\uFE0F" to """\u200Cadmin\uFE0F""",
            "\u2764\uFE0F\uFE0F" to "\u2764\uFE0F" + """\uFE0F""",
        )
    }

    @Test
    fun `a line break, a tab and a character of several signs stay`() {
        assertVisible(
            *listOf(
                "one\r\ntwo\tthree",
                "\uD83D\uDC69\u200D\uD83D\uDCBB",
                "\u05D0\u05D1 1",
                "\u0645\u06CC\u200C\u062E\u0648",
                "\u2764\uFE0F 1\uFE0F\u20E3",
                "",
                "plain [31m",
            ).map { it to it }
                .toTypedArray(),
        )
    }

    /** JSON can have one half of a character, and a font shows nothing or a box for it. */
    @Test
    fun `a half of a character is visible as its number`() {
        assertVisible(
            "ad\uD83Dmin" to """ad\uD83Dmin""",
            "\uDC69admin\uD83D" to """\uDC69admin\uD83D""",
            "\uD83D\uDC69" to "\uD83D\uDC69",
        )
    }

    /** The user chooses between names, so two names that differ must look different. */
    @Test
    fun `a name shows each sign that a line leaves out`() {
        mapOf(
            "\u001B[0m" to """\u001B[0m""",
            "\u001B[0mprod" to """\u001B[0mprod""",
            "\u009B31mprod" to """\u009B31mprod""",
            "\u001B]8;;https://example.org\u0007prod" to """\u001B]8;;https://example.org\u0007prod""",
            "prod\n" to """prod\u000A""",
            " prod\u00A0" to """\u0020prod\u00A0""",
            " " to """\u0020""",
            "  " to """\u0020\u0020""",
            "" to "\"\"",
            "two words" to "two words",
            "caf\u00E9 \u0928\u093F" to "caf\u00E9 \u0928\u093F",
            "cafe\u0301" to """cafe\u0301""",
            "\u212B" to """\u212B""",
            "a\u2010b\u2011c\u2013d-e" to """a\u2010b\u2011c\u2013d-e""",
            "prod\u00A0eu\u2003a\u202Fb\u3000c" to """prod\u00A0eu\u2003a\u202Fb\u3000c""",
            "pr\rod\tand\nline" to """pr\u000Dod\u0009and\u000Aline""",
            """C:\new""" to """C:\\new""",
            "\"\"" to """\"\"""",
            """a "word"""" to """a "word"""",
            "safe\u202Egpj.exe" to """safe\u202Egpj.exe""",
            "x".repeat(1_000) to "x".repeat(1_000),
            "x".repeat(1_000_000) to "x".repeat(1_000) + "… [1000000]",
        ).forEach { (name, expected) -> assertEquals(expected, visibleName(name)) }
    }

    @Test
    fun `two names that differ look different`() {
        val names =
            listOf(
                "",
                "\"\"",
                """\"\"""",
                """\\"\\"""",
                "prod ",
                """prod\u0020""",
                """prod\\u0020""",
                "prod eu",
                "prod\u00A0eu",
                "prod\teu",
                "prod\neu",
                "prod\r\neu",
                "pro\rd eu",
                "prod\u001B[0m eu",
                "\u202Eprod eu",
                """\u202Eprod eu""",
                "caf\u00E9",
                "cafe\u0301",
                "q\u0307\u0323",
                "q\u0323\u0307",
                "\u00C5",
                "\u212B",
                "\u0958",
                "\u0915\u093C",
                "\uAC00",
                "\u1100\u1161",
                "a-b",
                "a\u2010b",
                "a\u2011b",
                "a\u2013b",
                "a\u2212b",
                "x".repeat(1_000),
                "x".repeat(1_001),
                "x".repeat(200_000),
                "x".repeat(1_000) + "… [1001]",
            )

        assertEquals(names.size, names.map { Normalizer.normalize(visibleName(it), Normalizer.Form.NFC) }.toSet().size)
    }

    /** systemd writes a dash in the name of a unit as `\x2d`, and the user compares it with the name on the server. */
    @Test
    fun `a label keeps its backslashes and shows each other sign as a name does`() {
        listOf("""/system-systemd\x2dcryptsetup""", """\\server\share\""")
            .forEach { assertEquals(it, visibleLabel(it)) }
        assertEquals("""a\\u202Eb""", visibleLabel("a\\\u202Eb"))

        listOf("", "\"\"", " prod\n", "safe\u202Egpj.exe", "\u001B[0mprod", "a\u2010b", "x".repeat(1_001))
            .forEach { assertEquals(visibleName(it), visibleLabel(it)) }
    }

    /** The space between the parts of a query has no effect, and its strings already have their own escapes. */
    @Test
    fun `a query keeps its lines and its backslashes`() {
        mapOf(
            "\n {job=`a`} \n" to "{job=`a`}",
            "{job=`a`}\r\n| json" to "{job=`a`}\n| json",
            "{job=`a`}\t| json" to "{job=`a`}\t| json",
            "{a=`e\u0301\u2010`}" to """{a=`e\u0301\u2010`}""",
            """{job=~"\\d+"}""" to """{job=~"\\d+"}""",
            "{a=`prod\u00A0eu`}" to """{a=`prod\u00A0eu`}""",
            "{a=`\u001B[0mprod`}\r" to """{a=`\u001B[0mprod`}""",
            "a\rb" to """a\u000Db""",
            "x".repeat(5_001) to "x".repeat(1_000) + "… [5001]",
        ).forEach { (query, expected) -> assertEquals(expected, visibleQuery(query)) }
    }

    private fun assertVisible(vararg texts: Pair<String, String>) =
        texts.forEach { (text, expected) -> assertEquals(expected, visibleText(text)) }

    @Test
    fun `a long text has its start and a mark`() {
        assertEquals("x".repeat(1_000), visibleStart("x".repeat(1_000)))
        assertEquals("x".repeat(1_000) + "…", visibleStart("x".repeat(1_000_000)))
        assertEquals("""safe\u202Egpj.exe""", visibleStart("safe\u202Egpj.exe"))
    }
}
