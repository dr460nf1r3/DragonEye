package org.dr460nf1r3.dragoneye.core.alerts

import org.junit.Assert.assertEquals
import org.junit.Test

class PatternOfAnyTest {
    @Test
    fun `finds each value as it is and nothing else`() {
        val values = listOf("a.b", """a|b\c""", "(x)[y]{z}", "^n$", "1*2+3?")
        val pattern = patternOfAny(values)

        val found = (values + listOf("axb", "a", "", "n")).filter { ("job" like pattern).matches(mapOf("job" to it)) }

        assertEquals(values, found)
        assertEquals("""a\.b|c""", patternOfAny(listOf("a.b", "c")))
    }
}
