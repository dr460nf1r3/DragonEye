package org.dr460nf1r3.dragoneye.data.news

import nl.adaptivity.xmlutil.EventType
import nl.adaptivity.xmlutil.XmlException
import nl.adaptivity.xmlutil.XmlReader

private const val ATOM = "http://www.w3.org/2005/Atom"
private val ROOTS = setOf("rss", "RDF", "feed")
private val ITEMS = setOf("item", "entry")

// An element of an extension can have the same name, for example the title of a picture.
private val NAMESPACES = setOf("", ATOM, "http://purl.org/rss/1.0/")

private val TEXTS = setOf(EventType.TEXT, EventType.CDSECT, EventType.IGNORABLE_WHITESPACE)

// The page in an entry of Atom has the most levels. The parser looks through the namespaces of all open elements.
private const val DEEPEST = 50

/**
 * Reads the items of a feed. The first element of each name counts, as in Grafana.
 *
 * Ported from public/app/plugins/panel/news/rss.ts and public/app/plugins/panel/news/atom.ts of Grafana 13.4.0
 * (AGPL-3.0-only).
 */
internal class FeedItems(
    private val reader: XmlReader,
) {
    fun read(): List<FeedDocument.Item> {
        val items = mutableListOf<FeedDocument.Item>()
        var isAtRoot = true
        while (reader.hasNext()) {
            if (next() == EventType.START_ELEMENT) {
                if (isAtRoot && reader.localName !in ROOTS) throw XmlException("The document is no feed")
                isAtRoot = false
                if (reader.localName in ITEMS) items += item()
            }
        }
        return items
    }

    private fun item(): FeedDocument.Item {
        val fields = mutableMapOf<String, String>()
        var event = next()
        while (event != EventType.END_ELEMENT) {
            if (event == EventType.START_ELEMENT) {
                field()?.let { (name, text) -> fields.putIfAbsent(name, text) }
            }
            event = next()
        }
        return FeedDocument.Item(
            title = fields.first("title"),
            link = fields.first("link").trim(),
            date = fields.first("pubDate", "published", "updated").trim(),
            content = fields.first("description", "content", "summary"),
        )
    }

    // Null for an element that is empty or not one of the feed.
    private fun field(): Pair<String, String>? {
        val name = reader.localName
        val isOfFeed = reader.namespaceURI in NAMESPACES
        val page = if (name == "link" && reader.namespaceURI == ATOM) reader.page() else ""
        val text = page + text()
        return if (isOfFeed && text.isNotBlank()) name to text else null
    }

    // The text of the element and of all elements in it.
    private fun text(): String =
        buildString {
            val level = reader.depth
            var event = next()
            while (event != EventType.END_ELEMENT || reader.depth > level) {
                if (event in TEXTS) append(reader.text)
                event = next()
            }
        }

    private fun next(): EventType {
        val event = reader.next()
        if (event == EventType.DOCDECL) throw XmlException("A feed must not have a document type")
        if (reader.depth > DEEPEST) throw XmlException("The elements of the feed are too deep")
        return event
    }
}

// An entry can also link to its source file or to a picture, and the first link without a type is the page.
private fun XmlReader.page(): String {
    val type = getAttributeValue(nsUri = "", localName = "rel")
    val address = getAttributeValue(nsUri = "", localName = "href").orEmpty()
    return if (type == null || type == "alternate") address else ""
}

private fun Map<String, String>.first(vararg names: String): String = names.firstNotNullOfOrNull(::get).orEmpty()
