package org.dr460nf1r3.dragoneye.feature.dashboards.event

import org.junit.Assert.assertEquals
import org.junit.Test

class WebAddressTest {
    @Test
    fun `the end of a sentence and a bracket around an address are not a part of it`() {
        assertEquals(listOf("https://a.example/x"), addressesIn("See https://a.example/x."))
        assertEquals(listOf("http://a.example/x"), addressesIn("Runbook (http://a.example/x), please read"))
        assertEquals(listOf("https://a.example/a_(b)"), addressesIn("https://a.example/a_(b)"))
        assertEquals(
            listOf("https://a.example/?q=1,2", "HTTPS://b.example"),
            addressesIn("https://a.example/?q=1,2 HTTPS://b.example!"),
        )
    }

    @Test
    fun `each kind of space ends an address`() {
        listOf(" ", "\n", "\u00A0", "\u2003", "\u3000").forEach { space ->
            assertEquals(listOf("https://a.example/x"), addressesIn("https://a.example/x${space}is down"))
        }
    }

    @Test
    fun `nothing but a web address opens`() {
        val others = "javascript:alert(1) intent://scan file:///etc/hosts www.example.org mailto:a@b.example"

        assertEquals(emptyList<String>(), addressesIn(others))
    }

    private fun addressesIn(text: String) = webAddressesIn(text).map(text::substring)
}
