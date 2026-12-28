package org.dr460nf1r3.dragoneye.data.news

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import kotlin.random.Random

private const val FEED = "<rss><channel><item><title>&x;</title></item></channel></rss>"
private const val LARGEST = 1_000_000

/**
 * A feed comes from a server that the user does not operate. The library of the parser has one file for the JVM and for
 * Android, so these tests run the parser of the phone.
 */
class FeedSafetyTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun `refuses an entity that loads a file`() {
        val address = secret().toURI()

        assertNull(FeedDocument.parse("""<!DOCTYPE rss [<!ENTITY x SYSTEM "$address">]>$FEED"""))
        assertNull(FeedDocument.parse("""<!DOCTYPE rss [<!ENTITY x PUBLIC "x" "$address">]>$FEED"""))
    }

    @Test
    fun `refuses a parameter entity and an external subset`() {
        val address = secret().toURI()

        assertNull(FeedDocument.parse("""<!DOCTYPE rss [<!ENTITY % y SYSTEM "$address"> %y;]>$FEED"""))
        assertNull(FeedDocument.parse("""<!DOCTYPE rss [<!ENTITY % y "a"><!ENTITY x "%y;">]>$FEED"""))
        assertNull(FeedDocument.parse("""<!DOCTYPE rss SYSTEM "$address">$FEED"""))
        assertNull(FeedDocument.parse("""<!DOCTYPE rss PUBLIC "x" "$address">${feed("x")}"""))
    }

    /** The parser puts parameter entities into each other while it reads the document type. */
    @Test(timeout = 5_000)
    fun `refuses an entity that grows`() {
        val general = (1..9).joinToString("") { """<!ENTITY x$it "${"&x${it - 1};".repeat(10)}">""" }
        val parameters = (1..9).joinToString("") { """<!ENTITY % x$it "${"%x${it - 1};".repeat(10)}">""" }

        assertNull(FeedDocument.parse("""<!DOCTYPE rss [<!ENTITY x0 "ha">$general<!ENTITY x "&x9;">]>$FEED"""))
        assertNull(FeedDocument.parse("""<!DOCTYPE rss [<!ENTITY % x0 "ha">$parameters<!ENTITY x "%x9;">]>$FEED"""))
    }

    @Test
    fun `an entity without a document type is unknown`() {
        assertNull(FeedDocument.parse(FEED))
        assertEquals("a<b&c", titleOf(feed("a&lt;b&#38;&#x63;")))
    }

    @Test
    fun `finds a document type behind each part that can be before it`() {
        val before =
            listOf("", "\n", """<?xml version="1.0"?> """, "<!-- <rss> -->", "<?a <b?><!-- ?> --> ", "<!--> -->")

        before.forEach { assertFalse(it, isHarmless("$it<!DOCTYPE rss>$FEED")) }
        before.forEach { assertTrue(it, isHarmless("$it<rss><![CDATA[<!DOCTYPE html>]]></rss>")) }
    }

    @Test
    fun `no part can hide a tag with too many attributes`() {
        val large = "<b${(1..100).joinToString("") { " a$it=''" }}/>"
        val hidden =
            listOf(
                large,
                "<!--> -->$large",
                "<!-- ' -->$large",
                "<!--><a '-->${large.replace(oldChar = '\'', newChar = '"')}'>",
                "<![CDATA[ <a ' ]]>$large",
                "<?a ' ?>$large",
                "<?xml-a ' ?>$large",
                "<a b='>'/>$large",
                "<a b='\"'/>$large",
                "<a b='<!--'/>$large",
                large.replace(oldValue = "a50=''", newValue = "a50='<'"),
            )

        hidden.forEach { assertFalse(it, isHarmless("<rss>$it</rss>")) }
        assertFalse(isHarmless("<?xml version='?>'${large.removePrefix("<b").removeSuffix("/>")}?>$FEED"))
        assertTrue(isHarmless("<rss>${"<a b='>' c='\"'/>".repeat(100)}</rss>"))
    }

    @Test(timeout = 10_000)
    fun `refuses elements that are too deep, and reads each depth of a real feed`() {
        listOf("<a>", "<rss>", "<rss><channel><item><title>").forEach { start ->
            val open = start + "<b>".repeat((LARGEST - 2 * start.length) / 3)
            assertNull(FeedDocument.parse(open))
        }
        val deep = "<rss>${"<b>".repeat(100)}${"</b>".repeat(100)}</rss>"
        assertNull(FeedDocument.parse(deep))
        val page = "<div>".repeat(40) + "text" + "</div>".repeat(40)
        val entry = """<feed xmlns="http://www.w3.org/2005/Atom"><entry><content>$page</content></entry></feed>"""
        assertEquals(
            "text",
            FeedDocument
                .parse(entry)
                .orEmpty()
                .single()
                .content,
        )
    }

    @Test(timeout = 10_000)
    fun `a feed of the largest size is ready within seconds, whatever it has`() {
        val attributes = (1..200_000).joinToString("") { " a$it=''" }.take(LARGEST)
        val open = (1..45).joinToString("") { level -> "<a${(1..32).joinToString("") { " xmlns:n${level}x$it='a'" }}>" }
        val contents =
            listOf("<b$attributes/>", "$open${"<b/>".repeat(220_000)}${"</a>".repeat(45)}", "&amp;".repeat(200_000))

        contents.forEach { FeedDocument.parse("<rss><item><title>$it</title></item></rss>") }
    }

    @Test
    fun `an encoding that is not the one of the bytes does not hide a document type and does not stop the app`() {
        val title = feed("Grün")
        listOf("UTF-16", "UTF-16LE", "UTF-32", "EBCDIC-CP-US", "no-encoding", "").forEach { name ->
            val start = """<?xml version="1.0" encoding="$name"?>"""

            assertEquals(name, "Grün", titleOf(decoded("$start$title".toByteArray(), null)))
            assertNull(name, FeedDocument.parse(decoded("$start<!DOCTYPE rss>$title".toByteArray(), null)))
        }
    }

    @Test
    fun `a byte order mark is stronger than each name of an encoding`() {
        val text = """<?xml version="1.0" encoding="ISO-8859-1"?>${feed("Grün")}"""

        listOf(Charsets.UTF_8, Charsets.UTF_16LE, Charsets.UTF_16BE).forEach { real ->
            val bytes = "\uFEFF$text".toByteArray(real)
            listOf(null, Charsets.ISO_8859_1).forEach { declared ->
                assertEquals("$real", "Grün", titleOf(decoded(bytes, declared)))
            }
        }
    }

    @Test
    fun `a character that is not permitted does not reach the panel`() {
        listOf("\u0000", "&#0;", "&#x0;", "\u0001", "&#xFFFFFFFFF;", "&#x110000;", "&#xD800;").forEach { character ->
            val places = listOf("a${character}b", "<b$character/>", "<b a='$character'/>")
            places.forEach { place ->
                val title = titleOf(feed(place)).orEmpty()
                assertFalse(place, plainText(title).any { it < ' ' || it.isSurrogate() })
            }
        }
        assertNull(FeedDocument.parse("\u0000$FEED"))
        assertEquals("a \uD83D\uDE00", plainText("a &#x1F600;"))
    }

    /** Each part of a feed that breaks off, and feeds with other characters at places that chance selects. */
    @Test(timeout = 60_000)
    fun `a broken feed never stops the app`() {
        val feed =
            """<?xml version="1.0"?><!-- c --><rss xmlns:m="n"><channel><item m:a='b&amp;c'>""" +
                """<title><![CDATA[x]]>&#65;</title>""" +
                """<?p i?><link>y</link></item></channel></rss>"""
        val signs = "<>&;'\"/?![]=-: \u0000x#%\uD800"
        val chance = Random(seed = 1)

        feed.indices.forEach { FeedDocument.parse(feed.take(it)) }
        repeat(50_000) {
            val text = StringBuilder(feed)
            repeat(1 + chance.nextInt(3)) { text[chance.nextInt(text.length)] = signs[chance.nextInt(signs.length)] }
            FeedDocument.parse("$text")
        }
    }

    private fun feed(title: String) = FEED.replace(oldValue = "&x;", newValue = title)

    private fun titleOf(feed: String) =
        FeedDocument
            .parse(feed)
            .orEmpty()
            .singleOrNull()
            ?.title

    private fun secret(): File = folder.newFile().apply { writeText("secret") }
}
