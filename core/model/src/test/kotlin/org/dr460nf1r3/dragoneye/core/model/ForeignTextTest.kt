package org.dr460nf1r3.dragoneye.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class ForeignTextTest {
    @Test
    fun `a sign that changes the order of the others is removed`() {
        val signs = "\u061C\u200E\u200F\u202A\u202B\u202C\u202D\u202E\u2066\u2067\u2068\u2069\uFEFF"

        assertEquals("evil.exe", foreignText("evil$signs.exe"))
    }

    @Test
    fun `each line and each control character is a space`() {
        assertEquals("a b c d", foreignText("\u0000 a\r\n\tb\u2028c\u0085\u00A0 d\u001B"))
    }

    @Test
    fun `other scripts and joined emoji stay`() {
        listOf("می\u200Cخواهم", "👩\u200D🚀", "שלום", "日本").forEach { assertEquals(it, foreignText(it)) }
    }

    @Test
    fun `a long text has an end, and no half of a character`() {
        assertEquals("aaaa…", foreignText("a".repeat(900_000), longest = 5))
        assertEquals("aaa…", foreignText("aaa👩👩", longest = 5))
        assertEquals("aaa👩", foreignText("aaa👩", longest = 5))
    }
}
