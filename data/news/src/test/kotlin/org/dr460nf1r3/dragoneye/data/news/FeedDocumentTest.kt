package org.dr460nf1r3.dragoneye.data.news

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Ported from public/app/plugins/panel/news/rss.test.ts and public/app/plugins/panel/news/atom.test.ts of Grafana
 * 13.4.0 (AGPL-3.0-only), with the files in `fixtures`.
 */
class FeedDocumentTest {
    @Test
    fun `reads an RSS feed`() {
        val expected =
            FeedDocument.Item(
                title = "A fake item",
                link = "https://www.example.net/2022/02/10/something-fake/",
                date = "Thu, 10 Feb 2022 16:00:17 +0000",
                content = "A description of a fake blog post",
            )

        assertEquals(listOf(expected), FeedDocument.parse(fixture("rss.xml")))
    }

    @Test
    fun `reads an Atom feed`() {
        val item = FeedDocument.parse(fixture("atom.xml")).orEmpty().single()

        assertEquals("Why Testing Is The Best", item.title)
        assertEquals("https://www.example.com/2022/02/12/why-testing-is-the-best/", item.link)
        assertEquals("2022-02-12T08:00:00+00:00", item.date)
        assertTrue(item.content.trim().startsWith("Testing is the best"))
    }

    @Test
    fun `an Atom entry without a publication has the date of its update`() {
        val withoutDate = fixture("atom.xml").replace(Regex("<published>.*</published>"), "")
        val item = FeedDocument.parse(withoutDate).orEmpty().single()

        assertEquals("2022-02-13T08:00:00+00:00", item.date)
    }

    @Test
    fun `an Atom entry links to its page and not to its source or to a file`() {
        val item =
            entry(
                """
                <link rel="edit" href="https://example.org/edit"/>
                <link rel="enclosure" href="https://example.org/a.mp3"/>
                <link href="https://example.org/page"/><link rel="alternate" href="https://example.org/other"/>
                """.trimIndent(),
            )

        assertEquals("https://example.org/page", item.link)
    }

    @Test
    fun `an Atom entry without content has its summary, and markup inside of it is no problem`() {
        assertEquals("Short", entry("<summary>Short</summary>").content)
        val markup =
            """
            <content type="xhtml"><div xmlns="http://www.w3.org/1999/xhtml">One <b>two</b></div></content>
            """.trimIndent()
        assertEquals("One two", entry(markup).content)
    }

    @Test
    fun `a text goes on after an element in it, and so does its entry`() {
        val item = "<item><title>A <b>new</b> release</title><link>https://example.org/a</link></item>"

        val entry = FeedDocument.parse("<rss><channel>$item</channel></rss>").orEmpty().single()
        assertEquals("A new release" to "https://example.org/a", entry.title to entry.link)
    }

    @Test
    fun `an element of an extension does not replace the one of the feed`() {
        val feed =
            """
            <rss xmlns:media="http://search.yahoo.com/mrss/"><channel><item>
            <media:title>Picture</media:title><title>Entry</title>
            <media:group><title>Inside</title></media:group>
            </item></channel></rss>
            """.trimIndent()

        assertEquals(
            "Entry",
            FeedDocument
                .parse(feed)
                .orEmpty()
                .single()
                .title,
        )
    }

    @Test
    fun `reads the items of RSS 1`() {
        val feed =
            """
            <rdf:RDF xmlns:rdf="http://www.w3.org/1999/02/22-rdf-syntax-ns#" xmlns="http://purl.org/rss/1.0/">
            <channel><title>Feed</title></channel><item><title>Entry</title></item></rdf:RDF>
            """.trimIndent()

        assertEquals(listOf("Entry"), FeedDocument.parse(feed)?.map { it.title })
    }

    @Test
    fun `a page and a broken document are no feed, and a feed can be empty`() {
        assertNull(FeedDocument.parse("<html><body><item><title>x</title></item></body></html>"))
        assertNull(FeedDocument.parse("<rss><channel><item>"))
        assertNull(FeedDocument.parse(""))
        assertEquals(emptyList<FeedDocument.Item>(), FeedDocument.parse("<rss><channel/></rss>"))
    }

    private fun entry(content: String) =
        FeedDocument
            .parse("""<feed xmlns="http://www.w3.org/2005/Atom"><entry>$content</entry></feed>""")
            .orEmpty()
            .single()

    private fun fixture(name: String) = checkNotNull(javaClass.getResource("/fixtures/$name")).readText()
}
