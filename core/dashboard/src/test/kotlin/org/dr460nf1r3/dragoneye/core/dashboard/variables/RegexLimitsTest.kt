package org.dr460nf1r3.dragoneye.core.dashboard.variables

import org.dr460nf1r3.dragoneye.core.dashboard.regex.SlowRegexException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

private const val MANY = 1_000_000

/** An editor of a dashboard can write a pattern that would stop the app or fill its memory. */
class RegexLimitsTest {
    @Test
    fun `reads 200 levels of groups on a small stack and refuses more`() {
        var isRead = false
        val reader =
            Thread(
                null,
                { isRead = regexOf(nested(199)).finds("a") && DashboardRegex.parse(nested(200)) == null },
                "",
                STACK,
            )
        reader.start()
        reader.join()

        assertTrue(isRead)
        assertNull(DashboardRegex.parse(nested(50_000)))
    }

    @Test
    fun `refuses a pattern of more than 100,000 signs`() {
        assertNotNull(DashboardRegex.parse("a".repeat(100_000)))
        assertNull(DashboardRegex.parse("a".repeat(100_001)))
    }

    @Test(timeout = 20_000)
    fun `a large number of a repetition needs neither memory nor time`() {
        assertFalse(regexOf("/^a{1000000000}/").finds("a".repeat(MANY)))
        assertTrue(regexOf("/a{1,99999999999999999999}$/").finds("a".repeat(MANY)))
        assertFalse(regexOf("/((a{1000000000}){1000000000}){1000000000}/").finds("aaa"))
        assertSlow("/(){1000000000}/", text = "a")
        assertSlow("/((((a?){1000}){1000}){1000}){1000}b/", text = "a")
    }

    @Test(timeout = 20_000)
    fun `many empty groups in a repetition do not fill the memory`() {
        assertSlow("/(?:${"()".repeat(20_000)}a)*/", text = "a".repeat(100_000))
        assertSlow("/(?:${"()".repeat(20_000)}a)*?b/", text = "a".repeat(100_000))
    }

    @Test(timeout = 20_000)
    fun `groups that each round forgets count as work`() {
        assertSlow("/(?:a|${"(b)".repeat(20_000)})+c/", text = "ad".repeat(MANY))
    }

    @Test(timeout = 20_000)
    fun `the ways of a long text do not fill the memory`() {
        assertSlow("/^(?:a|b|c)*$/", text = "a".repeat(3 * MANY))
    }

    @Test(timeout = 20_000)
    fun `a set with many signs is as fast as a small one`() {
        val signs = (0..<45_000).map { (it * 2 % 40_000 + 1_000).toChar() }.filter { it !in "]\\-^\u2028\u2029" }
        val set = regexOf("/[${signs.joinToString("")}]$/")

        assertTrue(set.finds("a".repeat(MANY) + signs.last()))
        assertNotNull(DashboardRegex.parse("/[${"\\S".repeat(49_000)}]/"))
    }

    @Test
    fun `reads a long text with a usual pattern`() {
        val text = "web ".repeat(MANY) + "db"

        assertEquals(text.length - 2..<text.length, regexOf("/(\\w+)$/").findAll(text).single().range)
    }

    @Test(timeout = 20_000)
    fun `a replacement cannot grow without a limit`() {
        val text = "a".repeat(100_000)

        assertThrows(SlowRegexException::class.java) { text.replacedBy(regexOf("/a/g"), "$`$'") }
        assertThrows(SlowRegexException::class.java) { text.replacedBy(regexOf("/a/g"), "b".repeat(100_000)) }
        assertThrows(SlowRegexException::class.java) { text.replacedBy(regexOf("/a*/"), "$&".repeat(100_000)) }
    }

    private fun assertSlow(
        pattern: String,
        text: String,
    ) {
        assertThrows(SlowRegexException::class.java) { regexOf(pattern).finds(text) }
    }

    private fun regexOf(pattern: String): DashboardRegex = checkNotNull(DashboardRegex.parse(pattern))

    private fun nested(levels: Int): String = "/${"(".repeat(levels)}a${")".repeat(levels)}/"

    private companion object {
        // Android gives this to a thread of a coroutine.
        const val STACK = 1L shl 20
    }
}
