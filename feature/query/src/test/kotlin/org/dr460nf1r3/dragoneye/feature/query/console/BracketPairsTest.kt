package org.dr460nf1r3.dragoneye.feature.query.console

import org.junit.Assert.assertEquals
import org.junit.Test

/** A caret marks the cursor in the texts of this test. */
class BracketPairsTest {
    @Test
    fun `an opening bracket gets its other half, so the completion knows the place`() {
        assertEquals("up{^}", after(before = "up^", typed = "up{^"))
        assertEquals("rate(^)", after(before = "rate^", typed = "rate(^"))
        assertEquals("up[^]", after(before = "up^", typed = "up[^"))
        assertEquals("(up{^})", after(before = "(up^)", typed = "(up{^)"))
    }

    @Test
    fun `a bracket before a word stays alone, because the user puts it around the word`() {
        assertEquals("sum(^up", after(before = "sum^up", typed = "sum(^up"))
    }

    @Test
    fun `the typed other half steps over the one that is there`() {
        assertEquals("rate(up)^", after(before = "rate(up^)", typed = "rate(up)^)"))
        assertEquals("""{job="node"^}""", after(before = """{job="node^"}""", typed = """{job="node"^"}"""))
    }

    @Test
    fun `a quote gets its other half only at the start of a text`() {
        assertEquals("""{job="^"}""", after(before = "{job=^}", typed = """{job="^}"""))
        assertEquals("""{job="node"^}""", after(before = """{job="node^}""", typed = """{job="node"^}"""))
    }

    @Test
    fun `a deleted opening bracket takes the empty other half with it`() {
        assertEquals("up^", after(before = "up{^}", typed = "up^}"))
        assertEquals("up^a}", after(before = "up{^a}", typed = "up^a}"))
    }

    @Test
    fun `other changes stay as they are`() {
        assertEquals("up{job=\"a\"}^", after(before = "^", typed = "up{job=\"a\"}^"))
        assertEquals("ab^", after(before = "a^", typed = "ab^"))
        assertEquals("a^", after(before = "ab^", typed = "a^"))
        assertEquals("(^", after(before = "up{^", typed = "(^"))
    }

    private fun after(
        before: String,
        typed: String,
    ): String {
        val text = typed.withoutCursor()
        val cursor = typed.indexOf('^')
        val change = bracketChange(before.withoutCursor(), text, cursor) ?: return typed
        return text.take(cursor) + "^" + change.added + text.drop(cursor + change.removed)
    }

    private fun String.withoutCursor() = filterNot { it == '^' }
}
