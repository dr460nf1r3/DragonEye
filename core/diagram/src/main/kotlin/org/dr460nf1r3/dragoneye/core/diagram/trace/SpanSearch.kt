package org.dr460nf1r3.dragoneye.core.diagram.trace

private val SPACE = Regex("""[ \t\r\n]+""")

/**
 * If the span has one of the words of the [search] in any of its texts.
 * Ported from public/app/features/explore/TraceView/components/utils/filter-spans.tsx of Grafana 13.4.0 (Apache-2.0).
 */
internal fun Span.matches(search: String): Boolean {
    val words = search.trim().split(SPACE)
    val texts =
        sequenceOf(operation, service, kind, statusName.orEmpty(), statusMessage, library, state) +
            attributes.texts() + events.asSequence().flatMap { sequenceOf(it.name) + it.attributes.texts() } +
            serviceAttributes.texts()
    return id in words || texts.any { text -> words.any { text.contains(it, ignoreCase = true) } }
}

private fun List<Attribute>.texts() = asSequence().flatMap { sequenceOf(it.name, it.value) }
