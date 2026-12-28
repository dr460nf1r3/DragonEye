package org.dr460nf1r3.dragoneye.data.news

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.xml.sax.InputSource
import org.xml.sax.SAXException
import java.io.File
import java.io.StringReader

private const val FEED = "<rss><channel><item><title>&x;</title></item></channel></rss>"

/** A feed comes from a server that the user does not operate, so it must not reach the files of the app. */
class FeedSafetyTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun `refuses an entity that loads a file`() {
        val address = secret().toURI()

        assertNull(FeedDocument.parse("""<!DOCTYPE rss [<!ENTITY x SYSTEM "$address">]>$FEED"""))
        assertNull(FeedDocument.parse("""<!DOCTYPE rss SYSTEM "$address">$FEED"""))
    }

    @Test
    fun `refuses an entity that grows`() {
        val entities =
            (1..9).joinToString("") { """<!ENTITY x$it "${"&x${it - 1};".repeat(10)}">""" }

        assertNull(FeedDocument.parse("""<!DOCTYPE rss [<!ENTITY x0 "ha">$entities<!ENTITY x "&x9;">]>$FEED"""))
    }

    @Test
    fun `finds a document type behind each part that can be before it`() {
        val before = listOf("", "\n", """<?xml version="1.0"?> """, "<!-- <rss> -->", "<?a <b?><!-- ?> --> ")

        before.forEach { assertTrue(it, hasDocumentType("$it<!DOCTYPE rss>$FEED")) }
        before.forEach { assertFalse(it, hasDocumentType("$it<rss><![CDATA[<!DOCTYPE html>]]></rss>")) }
        assertFalse(hasDocumentType("<!-- open"))
    }

    /** The check of the text is the first barrier. This one works without it. */
    @Test
    fun `the parser itself loads nothing and stops at a document type`() {
        val document = """<!DOCTYPE rss [<!ENTITY x SYSTEM "${secret().toURI()}">]>$FEED"""
        val handler = FeedHandler()

        val error =
            assertThrows(SAXException::class.java) {
                StringReader(document).use { feedReader(handler).parse(InputSource(it)) }
            }

        assertEquals("A feed must not have a document type", error.message)
        assertEquals(emptyList<FeedDocument.Item>(), handler.items)
    }

    @Test
    fun `the parser has no external entities also without a handler`() {
        val reader = feedReader(FeedHandler())

        listOf("general", "parameter").forEach {
            assertFalse(reader.getFeature("http://xml.org/sax/features/external-$it-entities"))
        }
    }

    private fun secret(): File = folder.newFile("secret.txt").apply { writeText("secret") }
}
