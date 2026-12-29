package org.dr460nf1r3.dragoneye.core.logview

import org.junit.Assert.assertEquals
import org.junit.Test

class ShownTextTest {
    @Test
    fun `a line up to the limit stays as it is`() {
        val text = "x".repeat(SHOWN_CHARACTERS)

        assertEquals(text, shownText(text, isWrapped = true))
    }

    @Test
    fun `a longer line ends with an ellipsis`() {
        val text = "x".repeat(1_000_000)

        assertEquals("x".repeat(SHOWN_CHARACTERS) + "…", shownText(text, isWrapped = true))
    }

    @Test
    fun `a character of two halves is not cut`() {
        val start = "x".repeat(SHOWN_CHARACTERS - 1)

        assertEquals("$start…", shownText("$start😀 end", isWrapped = true))
    }

    @Test
    fun `a line has no colours of a terminal, and a character that turns the text is visible`() {
        val text = "\u001B[31mERROR\u001B[0m safe\u202Egpj.exe"

        assertEquals("ERROR safe\\u202Egpj.exe", shownText(text, isWrapped = true))
    }

    @Test
    fun `the colours of a terminal do not count for the limit`() {
        val text = "\u001B[31mx\u001B[0m".repeat(400)

        assertEquals("x".repeat(400), shownText(text, isWrapped = true))
    }

    @Test
    fun `a text with line breaks fits on one line`() {
        listOf("\r\n", "\n", "\r").forEach { lineBreak ->
            val text = "Exception${lineBreak}at a"

            assertEquals("Exception at a", shownText(text, isWrapped = false))
            assertEquals(text, shownText(text, isWrapped = true))
        }
    }
}
