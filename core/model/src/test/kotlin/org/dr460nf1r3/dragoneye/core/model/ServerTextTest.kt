package org.dr460nf1r3.dragoneye.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class ServerTextTest {
    @Test
    fun `a name cannot turn the text around it`() {
        assertEquals("safe gpj.exe", serverLine("safe \u202Egpj.exe"))
        assertEquals("one two", serverLine("one\ntwo\u2069\u200F"))
        assertEquals("\u2068\u05D0\u05D1 1\u2069", serverLine("\u05D0\u05D1 1"))
    }

    @Test
    fun `a long name is cut without a half of a character`() {
        assertEquals("a".repeat(99) + "…", serverLine("a".repeat(101)))
        assertEquals("a".repeat(100), serverLine("a".repeat(100)))
        assertEquals("a".repeat(98) + "…", serverLine("a".repeat(98) + "\uD83D\uDC09" + "b"))
    }

    @Test
    fun `a text of several lines keeps its lines`() {
        assertEquals("first\nsecond", serverText("first\r\nsecond\u202E", limit = 100))
        assertEquals("abc…", serverText("abcdef", limit = 4))
    }
}
