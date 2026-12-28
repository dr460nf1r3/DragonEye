package org.dr460nf1r3.dragoneye.core.dashboard.variables

import org.dr460nf1r3.dragoneye.core.dashboard.regex.SlowRegexException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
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

    @Test(timeout = 10_000)
    fun `a pattern with nested repetitions does not block the app`() {
        assertThrows(SlowRegexException::class.java) { matches(text = "/(x+x+)+y/", value = "x".repeat(5_000)) }
    }

    @Test(timeout = 20_000)
    fun `many texts together can take too long`() {
        val regex = checkNotNull(DashboardRegex.parse("/(x+x+)+y/"))
        val text = "x".repeat(14)

        assertFalse(regex.finds(text))
        assertThrows(SlowRegexException::class.java) { repeat(10_000) { regex.finds(text) } }
    }

    @Test
    fun `a usual pattern can read a large result`() {
        val regex = checkNotNull(DashboardRegex.parse("/^web-.*:91\\d+$/"))
        val text = "web-${"a".repeat(50)}:9100"

        assertTrue((1..200_000).all { regex.finds(text) })
    }

    @Test
    fun `finds the groups with and without a look-around`() {
        listOf("/(?<first>[a-z]+)-(\\d+)(x)?/", "/(?<first>[a-z]+)-(\\d+)(x)?(?!z)/").forEach { pattern ->
            val places = checkNotNull(DashboardRegex.parse(pattern)).findAll("a web-12, db-3").toList()

            assertEquals(
                pattern,
                listOf(
                    RegexMatch(2..7, listOf("web-12", "web", "12", null), mapOf("first" to "web")),
                    RegexMatch(10..13, listOf("db-3", "db", "3", null), mapOf("first" to "db")),
                ),
                places,
            )
        }
    }

    private fun matches(
        text: String,
        value: String,
    ): Boolean = DashboardRegex.parse(text)?.finds(value) == true
}
