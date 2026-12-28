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

    @Test
    fun `a line break, a tab and a character of several signs stay`() {
        assertVisible(
            *listOf("one\r\ntwo\tthree", "\uD83D\uDC69\u200D\uD83D\uDCBB", "\u05D0\u05D1 1", "", "plain [31m")
                .map { it to it }
                .toTypedArray(),
        )
    }

    private fun assertVisible(vararg texts: Pair<String, String>) =
        texts.forEach { (text, expected) -> assertEquals(expected, visibleText(text)) }
}
