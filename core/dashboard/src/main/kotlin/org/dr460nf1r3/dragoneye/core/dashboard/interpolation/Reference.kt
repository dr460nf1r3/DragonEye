package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

/** A place in a text where Grafana puts the value of a variable, for example `$job` or `${job:regex}`. */
internal data class Reference(
    val name: String,
    val path: FieldPath?,
    val format: String?,
)

/** Gives the parts of the [text] in their order. Reads it one time, so a reference in a value stays as it is. */
internal inline fun readParts(
    text: String,
    take: (part: String, reference: Reference?) -> Unit,
) {
    val reader = ReferenceReader(text)
    var start = 0
    var index = 0
    while (index < text.length) {
        val found = reader.read(index)
        if (found == null) {
            index += 1
        } else {
            if (start < index) take(text.substring(startIndex = start, endIndex = index), null)
            take(text.substring(startIndex = index, endIndex = found.end), found.reference)
            index = found.end
            start = index
        }
    }
    if (start < text.length) take(text.substring(start), null)
}

internal fun referencesIn(text: String): List<Reference> =
    buildList { readParts(text) { _, reference -> if (reference != null) add(reference) } }

internal fun namesIn(text: String): Set<String> = referencesIn(text).mapTo(mutableSetOf()) { it.name }

/** A reference stays in the [text] if [value] gives null. */
internal fun replaceReferences(
    text: String,
    value: (Reference) -> String?,
): String = buildString { readParts(text) { part, reference -> append(reference?.let(value) ?: part) } }
