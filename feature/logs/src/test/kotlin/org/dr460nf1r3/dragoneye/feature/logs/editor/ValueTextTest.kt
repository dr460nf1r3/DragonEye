package org.dr460nf1r3.dragoneye.feature.logs.editor

import org.junit.Assert.assertEquals
import org.junit.Test

class ValueTextTest {
    @Test
    fun `a value in a regular expression matches only itself`() {
        assertEquals("""web-1\.example:80\+""", alternativesWith(text = "", taken = "", value = "web-1.example:80+"))
        assertEquals("""a\\b\|c""", alternativesWith(text = "", taken = "", value = """a\b|c"""))
    }

    @Test
    fun `each value from the list is one more alternative`() {
        val first = alternativesWith(text = "", taken = "", value = "node")

        assertEquals("node|api", alternativesWith(text = first, taken = first, value = "api"))
        assertEquals("node|api", alternativesWith(text = "$first|", taken = first, value = "api"))
    }

    @Test
    fun `a value that ends with the sign of an alternative stays as it is`() {
        val first = alternativesWith(text = "", taken = "", value = "sda|")

        assertEquals("""sda\|""", first)
        assertEquals("""sda\||sdb\|""", alternativesWith(text = first, taken = first, value = "sdb|"))
    }

    @Test
    fun `the value takes the place of the text that found it`() {
        assertEquals("node|api", alternativesWith(text = "node|ap", taken = "node", value = "api"))
        assertEquals("api", alternativesWith(text = "ap", taken = "node", value = "api"))
    }

    @Test
    fun `a group and a set of characters stay whole`() {
        listOf("(node|api)", "x[|)]", """a\|""").forEach { pattern ->
            assertEquals("$pattern|db", alternativesWith(text = "$pattern|d", taken = "", value = "db"))
            assertEquals("d", searchIn("$pattern|d", taken = "", isRegex = true))
        }
    }

    @Test
    fun `the text behind the last alternative searches the list`() {
        assertEquals("ap", searchIn("node|ap", taken = "node", isRegex = true))
        assertEquals("node|ap", searchIn("node|ap", taken = "", isRegex = false))
        assertEquals("", searchIn("node", taken = "node", isRegex = true))
        assertEquals("", searchIn("node|", taken = "node", isRegex = true))
    }
}
