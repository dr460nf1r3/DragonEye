package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** The text comes from a server. The main thread or a small thread pool reads it, and nothing can stop the reader. */
class ReferenceReaderTest {
    @Test
    fun `an open reference does not make the reader look at the rest of the text again`() {
        OPEN.forEach { part -> assertLinear(part.repeat(SIZE / part.length)) }
    }

    @Test
    fun `no other text does it either`() {
        val random = Random(1)
        repeat(300) {
            val part = List(random.nextInt(from = 2, until = 14)) { PIECES.random(random) }.joinToString("")
            assertLinear("\${a" + part.repeat(400))
        }
    }

    private fun assertLinear(text: String) {
        val reader = ReferenceReader(text)
        text.indices.forEach(reader::read)

        assertTrue("${text.take(60)}: ${reader.steps} steps", reader.steps <= STEPS_FOR_SIGN * text.length)
    }

    private companion object {
        const val SIZE = 20_000
        const val STEPS_FOR_SIGN = 12
        val OPEN = listOf("\${a:", "\${a[", "\${a[\"", "\${a['x", "\${a.b", "[[a", "[[a:b", "\${a[1]", "[1]", "\$a")
        val PIECES = listOf("\${a", "[", "]", "\"", "'", ".", ":", "x", "[\"", "\"]", "}", "\$", "{")
    }
}
