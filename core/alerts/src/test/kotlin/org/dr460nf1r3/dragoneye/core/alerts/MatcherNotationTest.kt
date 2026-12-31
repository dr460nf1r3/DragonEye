package org.dr460nf1r3.dragoneye.core.alerts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MatcherNotationTest {
    @Test
    fun `reads each operator, with spaces and with quotes`() {
        val instance = "web-.*"
        mapOf(
            "severity=critical" to LabelMatcher(name = "severity", value = "critical"),
            " severity != info " to matcher("severity", LabelMatcher.Operation.NOT_EQUALS, "info"),
            "instance=~$instance" to matcher("instance", LabelMatcher.Operation.MATCHES, instance),
            """job!~"a|b"""" to matcher("job", LabelMatcher.Operation.NOT_MATCHES, "a|b"),
            "query=a=b" to LabelMatcher(name = "query", value = "a=b"),
            "team\u00a0=a\u00a0" to LabelMatcher(name = "team\u00a0", value = "a\u00a0"),
            "team=" to LabelMatcher(name = "team", value = ""),
        ).forEach { (text, matcher) -> assertEquals(text, matcher, text.toLabelMatcher()) }
    }

    @Test
    fun `reads what a chip shows`() {
        val matcher = LabelMatcher(name = "path", value = """C:\new "x"""" + "\nend")

        assertEquals(matcher, matcher.toString().toLabelMatcher())
    }

    @Test
    fun `reads a long value`() {
        val matcher = LabelMatcher(name = "path", value = "C:\\new ".repeat(5_000))

        assertEquals(matcher, matcher.toString().toLabelMatcher())
    }

    @Test
    fun `refuses what is not a matcher`() {
        listOf(
            "",
            "critical",
            "=critical",
            """severity="critical""",
            """severity=critical"""",
            """a="b"c"""",
            """a="b\ """.trim() + '"',
            "a=" + '"',
            "job=~(",
            "two words=x",
        ).forEach { assertNull(it, it.toLabelMatcher()) }
    }

    private fun matcher(
        name: String,
        operation: LabelMatcher.Operation,
        value: String,
    ) = LabelMatcher(name = name, value = value, operation = operation)
}
