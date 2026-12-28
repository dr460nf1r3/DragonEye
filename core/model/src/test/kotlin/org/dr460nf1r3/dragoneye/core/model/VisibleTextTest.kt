package org.dr460nf1r3.dragoneye.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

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

    private fun assertVisible(vararg texts: Pair<String, String>) =
        texts.forEach { (text, expected) -> assertEquals(expected, visibleText(text)) }

    @Test
    fun `a long text has its start and a mark`() {
        assertEquals("x".repeat(1_000), visibleStart("x".repeat(1_000)))
        assertEquals("x".repeat(1_000) + "…", visibleStart("x".repeat(1_000_000)))
        assertEquals("""safe\u202Egpj.exe""", visibleStart("safe\u202Egpj.exe"))
    }
}
