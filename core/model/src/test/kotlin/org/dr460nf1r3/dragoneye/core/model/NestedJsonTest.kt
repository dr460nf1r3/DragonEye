package org.dr460nf1r3.dragoneye.core.model

import kotlinx.serialization.json.JsonArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NestedJsonTest {
    @Test
    fun `a text that is nested too deep is never read`() {
        assertEquals(1, (jsonIn(nested(100)) as? JsonArray)?.size)
        assertNull(jsonIn(nested(101)))
        assertNull(jsonIn("[".repeat(1_000_000)))
    }

    @Test
    fun `a text that is not JSON has no value`() {
        listOf("", "{", "[1,,2]", "{\"a\"}").forEach { assertNull(it, jsonIn(it)) }
    }

    @Test
    fun `only the brackets outside of a text count`() {
        val brackets = "[".repeat(200)

        assertFalse(isNestedTooDeep("""["$brackets", "\"$brackets"]"""))
        assertFalse(isNestedTooDeep("[{}, []], ".repeat(200)))
        assertTrue(isNestedTooDeep("""["\\", $brackets]"""))
    }

    private fun nested(depth: Int) = "[".repeat(depth) + "1" + "]".repeat(depth)
}
