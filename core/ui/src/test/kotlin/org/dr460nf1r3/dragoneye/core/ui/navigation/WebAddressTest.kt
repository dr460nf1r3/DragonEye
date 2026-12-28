package org.dr460nf1r3.dragoneye.core.ui.navigation

import androidx.compose.ui.platform.UriHandler
import org.junit.Assert.assertEquals
import org.junit.Test

class WebAddressTest {
    private val opened = mutableListOf<String>()
    private val browser =
        object : UriHandler {
            override fun openUri(uri: String) {
                opened += uri
            }
        }

    /** Android ends an app that sends about a megabyte to another one. */
    @Test
    fun `only a web page with an address of a usual length opens`() {
        val pages = listOf("https://docs.example/", "HTTP://docs.example", "https://docs.example/".padEnd(2_048, 'a'))
        val others =
            listOf("https://docs.example/".padEnd(2_049, 'a'), "tel:123", "intent://scan/", "javascript:alert(1)", "")

        (pages + others).forEach(browser::openWeb)

        assertEquals(pages, opened)
    }
}
