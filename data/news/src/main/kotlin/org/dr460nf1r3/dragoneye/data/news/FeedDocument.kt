package org.dr460nf1r3.dragoneye.data.news

import org.xml.sax.InputSource
import org.xml.sax.SAXException
import org.xml.sax.XMLReader
import java.io.StringReader
import javax.xml.parsers.SAXParserFactory

private const val LEXICAL_HANDLER = "http://xml.org/sax/properties/lexical-handler"

// The parser of Android and the one of Java both know these, and neither knows the features of the other one.
private val EXTERNAL_ENTITIES =
    listOf("general", "parameter").map { "http://xml.org/sax/features/external-$it-entities" }

/** Reads RSS and Atom. It refuses each document with a document type, so an entity can neither grow nor load a file. */
internal object FeedDocument {
    /** Null if the [text] is no feed. */
    fun parse(text: String): List<Item>? =
        if (hasDocumentType(text)) {
            null
        } else {
            try {
                val handler = FeedHandler()
                StringReader(text).use { feedReader(handler).parse(InputSource(it)) }
                handler.items.takeIf { handler.isFeed }
            } catch (_: SAXException) {
                null
            }
        }

    /** The texts as they are in the document, with their markup. A part that the document does not have is empty. */
    data class Item(
        val title: String,
        val link: String,
        val date: String,
        val content: String,
    )
}

/** The [handler] gets the content, and it stops the parser at a document type. */
internal fun feedReader(handler: FeedHandler): XMLReader =
    SAXParserFactory
        .newInstance()
        .apply { isNamespaceAware = true }
        .newSAXParser()
        .xmlReader
        .apply {
            EXTERNAL_ENTITIES.forEach { setFeature(it, false) }
            setProperty(LEXICAL_HANDLER, handler)
            contentHandler = handler
            entityResolver = handler
            errorHandler = handler
        }

/** A document type is only valid before the first element. In a text it is a part of the text. */
internal fun hasDocumentType(text: String): Boolean {
    var place = text.indexOf('<')
    while (place >= 0) {
        val end =
            when {
                text.startsWith("<?", place) -> "?>"
                text.startsWith("<!--", place) -> "-->"
                else -> return text.startsWith("<!", place)
            }
        val next = text.indexOf(end, place)
        place = if (next < 0) next else text.indexOf('<', next)
    }
    return false
}
