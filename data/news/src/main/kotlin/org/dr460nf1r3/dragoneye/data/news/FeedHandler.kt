package org.dr460nf1r3.dragoneye.data.news

import org.xml.sax.Attributes
import org.xml.sax.InputSource
import org.xml.sax.SAXException
import org.xml.sax.ext.DefaultHandler2

private const val ATOM = "http://www.w3.org/2005/Atom"
private val ROOTS = setOf("rss", "RDF", "feed")
private val ITEMS = setOf("item", "entry")

// An element of an extension can have the same name, for example the title of a picture.
private val NAMESPACES = setOf("", ATOM, "http://purl.org/rss/1.0/")

/**
 * Collects the items of a feed. The first element of each name counts, as in Grafana.
 *
 * Ported from public/app/plugins/panel/news/rss.ts and public/app/plugins/panel/news/atom.ts of Grafana 13.4.0
 * (AGPL-3.0-only).
 */
internal class FeedHandler : DefaultHandler2() {
    val items = mutableListOf<FeedDocument.Item>()
    var isFeed = false
        private set
    private var isAtRoot = true
    private var fields: Map<String, String>? = null
    private var depth = 0
    private val text = StringBuilder()

    override fun startElement(
        uri: String,
        localName: String,
        qName: String,
        attributes: Attributes,
    ) {
        val open = fields
        when {
            isAtRoot -> {
                isFeed = localName in ROOTS
                isAtRoot = false
            }

            open == null -> {
                if (localName in ITEMS) fields = emptyMap()
            }

            else -> {
                depth += 1
                if (depth == 1) {
                    text.clear()
                    if (uri == ATOM && localName == "link") fields = pageOf(attributes) + open
                }
            }
        }
    }

    override fun characters(
        characters: CharArray,
        start: Int,
        length: Int,
    ) {
        if (depth > 0) text.appendRange(value = characters, startIndex = start, endIndex = start + length)
    }

    override fun endElement(
        uri: String,
        localName: String,
        qName: String,
    ) {
        val open = fields ?: return
        when (depth) {
            0 -> {
                items += open.toItem()
                fields = null
            }

            1 -> {
                if (uri in NAMESPACES && text.isNotBlank()) fields = mapOf(localName to "$text") + open
                depth = 0
            }

            else -> {
                depth -= 1
            }
        }
    }

    override fun startDTD(
        name: String,
        publicId: String?,
        systemId: String?,
    ): Unit = throw SAXException("A feed must not have a document type")

    override fun resolveEntity(
        name: String?,
        publicId: String?,
        baseUri: String?,
        systemId: String,
    ): InputSource = throw SAXException("A feed must not load another file")
}

// An entry can also link to its source file or to a picture, and the first link without a type is the page.
private fun pageOf(attributes: Attributes): Map<String, String> {
    val address = attributes.getValue("href").orEmpty()
    val isPage = attributes.getValue("rel").let { it == null || it == "alternate" }
    return if (isPage && address.isNotBlank()) mapOf("link" to address) else emptyMap()
}

private fun Map<String, String>.toItem() =
    FeedDocument.Item(
        title = first("title"),
        link = first("link").trim(),
        date = first("pubDate", "published", "updated").trim(),
        content = first("description", "content", "summary"),
    )

private fun Map<String, String>.first(vararg names: String): String = names.firstNotNullOfOrNull(::get).orEmpty()
