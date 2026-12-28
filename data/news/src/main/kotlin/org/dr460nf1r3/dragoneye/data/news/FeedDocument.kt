package org.dr460nf1r3.dragoneye.data.news

import nl.adaptivity.xmlutil.ExperimentalXmlUtilApi
import nl.adaptivity.xmlutil.XmlException
import nl.adaptivity.xmlutil.core.KtXmlReader

/**
 * Reads RSS and Atom. The library of the parser has one file for the JVM and for Android, so the tests run the parser
 * of the phone. It has no access to files or to the network.
 */
internal object FeedDocument {
    /** Null if the [text] is no feed. */
    @OptIn(ExperimentalXmlUtilApi::class)
    fun parse(text: String): List<Item>? =
        if (isHarmless(text)) {
            try {
                KtXmlReader(text, expandEntities = true).use { FeedItems(it).read() }
            } catch (_: XmlException) {
                null
            } catch (_: IllegalStateException) {
                null
            } catch (_: IllegalArgumentException) {
                null
            }
        } else {
            null
        }

    /** The texts as they are in the document, with their markup. A part that the document does not have is empty. */
    data class Item(
        val title: String,
        val link: String,
        val date: String,
        val content: String,
    )
}
