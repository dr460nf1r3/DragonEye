package org.dr460nf1r3.dragoneye.data.news

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class FeedTextTest {
    /** Ported from public/app/plugins/panel/news/utils.test.ts of Grafana 13.4.0 (AGPL-3.0-only). */
    @Test
    fun `shows markup as plain text`() {
        val post =
            """
            <p>Amsterdam, we&rsquo;re coming back!</p>

            <p>Mark your calendars for May 13-14, 2020....</p>
            """.trimIndent()

        assertEquals("Amsterdam, we’re coming back! Mark your calendars for May 13-14, 2020....", plainText(post))
        assertEquals(
            "With markup and a script.",
            plainText("<p>With <b>markup</b> and a script.</p><script>x()</script>"),
        )
        assertEquals("a b", plainText("a<br/>b<!-- hidden --><STYLE>p {}</STYLE>"))
        assertEquals("one two", plainText("<ul><li>one</li><li>two</li></ul>"))
    }

    @Test
    fun `a sign that is no tag stays, and a tag that is cut off goes`() {
        assertEquals("1 < 2 && 3 > 2", plainText("1 < 2 && 3 > 2"))
        assertEquals("Read", plainText("Read <a href=https://example.org"))
    }

    @Test
    fun `reads entities by name and by number`() {
        assertEquals("ä € \uD83D\uDC09 <b>", plainText("&auml; &#8364; &#x1F409; &lt;b&gt;"))
        assertEquals("&unknown; &#0; &#x110000; &#99999999999;", plainText("&unknown; &#0; &#x110000; &#99999999999;"))
    }

    @Test
    fun `the encoding comes from the server, then from the document`() {
        val declared = """<?xml version="1.0" encoding="ISO-8859-1"?><rss>ä</rss>"""
        val bytes = declared.toByteArray(Charsets.ISO_8859_1)

        assertEquals(declared, decoded(bytes, declared = null))
        assertEquals(declared, decoded(declared.toByteArray(), declared = Charsets.UTF_8))
        assertEquals("<rss>ä</rss>", decoded("\uFEFF<rss>ä</rss>".toByteArray(), declared = null))
        val unknown = """<?xml encoding="no-such"?>ä"""
        assertEquals(unknown, decoded(unknown.toByteArray(), declared = null))
    }

    @Test
    fun `reads the dates of RSS and of Atom`() {
        val expected = Instant.parse("2022-02-10T16:00:17Z")

        assertEquals(expected, feedDate("Thu, 10 Feb 2022 16:00:17 +0000"))
        assertEquals(expected, feedDate("Thu, 10 Feb 2022 16:00:17 GMT"))
        assertEquals(expected, feedDate("2022-02-10T17:00:17+01:00"))
        assertNull(feedDate("yesterday"))
        assertNull(feedDate(""))
    }

    /** A pattern that starts its search for an end again at each tag would need minutes for such a text. */
    @Test(timeout = 10_000)
    fun `a text of the largest size is ready within seconds`() {
        listOf("<script", "<!--", "<p", "&amp;", "<p>x</p>", "<?", " ").forEach { part ->
            val text = part.repeat(1_000_000 / part.length)
            val feed = "<rss><channel><item><title><![CDATA[$text]]></title></item></channel></rss>"

            assertTrue(plainText(text).length <= text.length)
            val item = checkNotNull(FeedDocument.parse(feed)).single()
            assertEquals(text, item.title.ifEmpty { text })
            assertFalse(hasDocumentType(text))
        }
    }
}
