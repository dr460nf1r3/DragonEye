package org.dr460nf1r3.dragoneye.feature.logs.editor

import org.junit.Assert.assertEquals
import org.junit.Test

class ValueTextTest {
    @Test
    fun `a value in a regular expression matches only itself`() {
        assertEquals("""web-1\.example:80\+""", alternativesWith(text = "", search = "", value = "web-1.example:80+"))
        assertEquals("""a\\b\|c""", alternativesWith(text = "", search = "", value = """a\b|c"""))
    }

    @Test
    fun `each value from the list is one more alternative`() {
        val first = alternativesWith(text = "", search = "", value = "node")

        assertEquals("node|api", alternativesWith(text = first, search = "", value = "api"))
        assertEquals("node|api", alternativesWith(text = "$first|", search = "", value = "api"))
    }

    @Test
    fun `the value takes the place of the text that found it`() {
        assertEquals("node|api", alternativesWith(text = "node|ap", search = "ap", value = "api"))
        assertEquals("api", alternativesWith(text = "ap", search = "ap", value = "api"))
    }

    @Test
    fun `the text behind the last alternative searches the list`() {
        assertEquals("ap", searchIn("node|ap", taken = "node", isRegex = true))
        assertEquals("node|ap", searchIn("node|ap", taken = "", isRegex = false))
        assertEquals("", searchIn("node", taken = "node", isRegex = true))
        assertEquals("", searchIn("node|", taken = "node", isRegex = true))
    }
}
