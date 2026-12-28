package org.dr460nf1r3.dragoneye.core.logs.line

import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.core.logs.LogStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.time.Instant

class KeyedLineTest {
    @Test
    fun `equal lines have different keys`() {
        val keys = List(3) { line("same") }.withKeys().map { it.key }

        assertEquals(3, keys.toSet().size)
    }

    @Test
    fun `lines with one time and the same hash have different keys`() {
        assertEquals("Aa".hashCode(), "BB".hashCode())

        val (first, second) = listOf(line("Aa"), line("BB")).withKeys().map { it.key }

        assertNotEquals(first, second)
    }

    @Test
    fun `a nanosecond makes another key`() {
        val lines = listOf(line("a", nano = 1), line("a", nano = 2)).withKeys()

        val (first, second) = lines.map { it.key.substringBefore('#') }

        assertNotEquals(first, second)
    }

    @Test
    fun `an older page and newer lines do not change the keys`() {
        val shown = listOf(line("b", nano = 5), line("a", nano = 4), line("a", nano = 4))

        val more = (listOf(line("new", nano = 9)) + shown + line("old", nano = 1)).withKeys()

        assertEquals(shown.withKeys(), more.drop(1).dropLast(1))
    }

    private fun line(
        text: String,
        nano: Long = 0,
    ) = LogLine(time = Instant.ofEpochSecond(0, nano), text = text, stream = LogStream(mapOf("job" to "web")))
}
