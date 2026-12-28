package org.dr460nf1r3.dragoneye.core.dashboard.variables

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Ported from packages/grafana-data/src/text/string.test.ts of Grafana 13.4.0 (Apache-2.0). */
class GrafanaRegexTest {
    @Test
    fun `a plain text must match the whole value`() {
        assertTrue(matches(text = "validRegexp", value = "validRegexp"))
        assertFalse(matches(text = "validRegexp", value = "xvalidRegexpx"))
    }

    @Test
    fun `a text between slashes can match a part`() {
        assertTrue(matches(text = "/validRegexp/", value = "xvalidRegexpx"))
        assertTrue(matches(text = "/a/b/", value = "xa/bx"))
    }

    @Test
    fun `uses the flags`() {
        assertEquals(listOf(true, true), listOf("/abc/g", "/abc/gimys").map { DashboardRegex.parse(it)?.isGlobal })
        assertTrue(matches(text = "/abc/gi", value = "ABC"))
        assertTrue(matches(text = "/a.b/s", value = "a\nb"))
        assertFalse(matches(text = "/a.b/", value = "a\nb"))
    }

    @Test
    fun `refuses a text that starts with a slash and is not an expression`() {
        listOf("/abc/ig", "/abc/sg", "/etc/hostname", "/abc/x").forEach { text ->
            assertNull(text, DashboardRegex.parse(text))
        }
    }

    private fun matches(
        text: String,
        value: String,
    ): Boolean = DashboardRegex.parse(text)?.run { regex.containsMatchIn(value) } == true
}
