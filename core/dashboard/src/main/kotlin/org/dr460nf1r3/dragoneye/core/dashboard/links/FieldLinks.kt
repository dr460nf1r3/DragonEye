package org.dr460nf1r3.dragoneye.core.dashboard.links

import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.Interpolation
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.TextBudget
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.address
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.label
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.readParts
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.LinkBase
import org.dr460nf1r3.dragoneye.core.dashboard.model.LinkValues

/**
 * Gives the values of the dashboard to the links of the values. The names that only a value has get none. All links
 * share one budget, so many of them cannot take the room of the titles.
 */
internal class FieldLinks(
    private val base: LinkBase,
) {
    private val budget = TextBudget()

    fun resolved(
        link: DataLink,
        values: Interpolation,
    ): DataLink {
        val own = values.within(budget)
        val written = link.inOneLine()
        return written.copy(
            base = base,
            values = LinkValues(title = valuesIn(written.title, own::label), url = valuesIn(written.url, own::address)),
        )
    }
}

/** The author can write an address over several lines. */
internal fun DataLink.inOneLine(): DataLink = copy(url = url.lines().joinToString(""))

/**
 * The [text] with the [known] values and the ones that [value] gives. It is read one time, as in Grafana, so a
 * reference in a value stays as it is.
 */
internal fun filled(
    text: String,
    known: Map<String, String>,
    value: (String) -> String,
): String =
    buildString {
        readParts(text) { part, reference -> append(if (reference == null) part else known[part] ?: value(part)) }
    }

// A reference without a value, or without room for it, stays as it is.
private fun valuesIn(
    text: String,
    value: (String) -> String,
): Map<String, String> {
    val values = mutableMapOf<String, String>()
    readParts(text) { part, reference ->
        if (reference != null) {
            val found = value(part)
            if (found == part) values -= part else values[part] = found
        }
    }
    return values
}
