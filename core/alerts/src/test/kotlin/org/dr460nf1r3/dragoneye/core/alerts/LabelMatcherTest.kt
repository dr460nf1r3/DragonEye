package org.dr460nf1r3.dragoneye.core.alerts

import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher.Operation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LabelMatcherTest {
    private val labels = mapOf("job" to "node", "path" to "a\nb")

    @Test
    fun `compares the whole value`() {
        assertTrue(matches("job", Operation.EQUALS, "node"))
        assertFalse(matches("job", Operation.EQUALS, "nod"))
        assertFalse(matches("job", Operation.NOT_EQUALS, "node"))
        assertTrue(matches("job", Operation.NOT_EQUALS, "nod"))
    }

    @Test
    fun `a pattern must match the whole value`() {
        assertTrue(matches("job", Operation.MATCHES, "n.*|x"))
        assertFalse(matches("job", Operation.MATCHES, "od"))
        assertFalse(matches("job", Operation.MATCHES, "x|nod"))
        assertTrue(matches("job", Operation.NOT_MATCHES, "od"))
        assertFalse(matches("job", Operation.NOT_MATCHES, "no(d)e"))
        assertFalse(matches("path", Operation.MATCHES, "a.b"))
    }

    /** Alertmanager reads a missing label as an empty value. A silence can thus match more alerts than expected. */
    @Test
    fun `a missing label is an empty value`() {
        assertTrue(matches("zone", Operation.EQUALS, ""))
        assertTrue(matches("zone", Operation.NOT_EQUALS, "eu"))
        assertTrue(matches("zone", Operation.MATCHES, ".*"))
        assertTrue(matches("zone", Operation.NOT_MATCHES, ".+"))
        assertFalse(matches("zone", Operation.MATCHES, ".+"))
    }

    /** Java accepts a lookahead and Alertmanager does not, so the pattern must not count as valid. */
    @Test
    fun `an invalid pattern matches nothing`() {
        listOf("(", "(?=n)node").forEach { pattern ->
            val matchers =
                listOf(Operation.MATCHES, Operation.NOT_MATCHES).map {
                    LabelMatcher(name = "job", value = pattern, operation = it)
                }

            matchers.forEach { matcher ->
                assertFalse("$matcher", matcher.isValid)
                assertFalse("$matcher", matcher.matches(labels))
            }
        }
        assertTrue(("job" equalTo "(").isValid)
    }

    @Test
    fun `a matcher has the notation of Alertmanager`() {
        assertEquals("""job="a\"b\\c\n"""", ("job" equalTo """a"b\c""" + System.lineSeparator()).toString())
        assertEquals("""job!~"a|b"""", ("job" like "a|b").copy(operation = Operation.NOT_MATCHES).toString())
    }

    private fun matches(
        name: String,
        operation: Operation,
        value: String,
    ) = LabelMatcher(name = name, value = value, operation = operation).matches(labels)
}
