package org.dr460nf1r3.dragoneye.core.transform.standard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class JsonTextTest {
    /** Each level needs a part of the stack, and no code can continue after the stack is full. */
    @Test
    fun `a text that is nested too deep is not JSON`() {
        val deep = 200_000

        assertNull(valueOfJson("[".repeat(deep) + "]".repeat(deep)))
        assertNull(valueOfJson("""{"a":""".repeat(deep) + "1" + "}".repeat(deep)))
        assertEquals("[[1.5]]", valueOfJson("[[1.50]]"))
    }
}
