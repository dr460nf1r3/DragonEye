package org.dr460nf1r3.dragoneye.feature.logs.detail

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LineTextTest {
    @Test
    fun `a short line is one part, also an empty one`() {
        assertEquals(listOf("up"), partsOf("up"))
        assertEquals(listOf(""), partsOf(""))
    }

    @Test
    fun `the parts of a long line have all characters`() {
        val lines = listOf("word ".repeat(3_000), "x".repeat(9_999), "y".repeat(PART_LENGTH * 2))

        lines.forEach { line ->
            val parts = partsOf(line)
            assertEquals(line, parts.joinToString(""))
            assertTrue(parts.all { it.length in 1..PART_LENGTH })
        }
    }

    @Test
    fun `a part ends behind a space if there is one near its end`() {
        val text = "x".repeat(PART_LENGTH - 10) + " " + "y".repeat(100)

        assertEquals("y".repeat(100), partsOf(text).last())
        assertEquals(PART_LENGTH, partsOf("a " + "x".repeat(PART_LENGTH)).first().length)
    }

    @Test
    fun `a character of two code units stays whole`() {
        val text = "x".repeat(PART_LENGTH - 1) + "🐉" + "y"

        assertEquals("🐉y", partsOf(text).last())
    }
}
