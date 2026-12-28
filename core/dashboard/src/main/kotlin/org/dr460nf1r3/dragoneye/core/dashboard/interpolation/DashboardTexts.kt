package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent

private const val SEPARATOR = "\u0000"

/** For the other texts of a query, which have no default format of the data source. */
internal fun Interpolation.plain(text: String): String = replace(text, ValueFormat.GLOB)

/** For the address of a link. A value cannot add a part to it. */
internal fun Interpolation.address(text: String): String = written(text, AddressWriter(this))

/** For a text that the user reads. */
internal fun Interpolation.label(text: String): String = replace(text, ValueFormat.TEXT)

/** For the text of a text panel. A value must not become markup, or a link could show another page as a part of it. */
internal fun Interpolation.content(text: PanelContent.Text): String =
    written(text.content, ContentWriter(text.format, zone))

/** For the UID of a data source. A query has one data source, so the first one of a list counts. */
internal fun Interpolation.source(text: String): String =
    replaceReferences(text) { reference -> valueOf(reference)?.run { values.firstOrNull() }?.takeIf(budget::take) }

/** One text for each value, if a variable in the [text] has several of them. */
internal fun Interpolation.each(text: String): List<String> =
    replaceReferences(text) { reference ->
        valueOf(reference)?.run { (fixedText ?: values.joinToString(SEPARATOR)).takeIf(budget::take) }
    }.split(SEPARATOR)

/** All sources that the [text] stands for. A variable of a dashboard can ask several ones. */
internal fun Interpolation.sources(text: String): List<String> {
    val isOnlyReference = replaceReferences(text) { "" }.isEmpty()
    val reference = referencesIn(text).singleOrNull()
    val all = if (isOnlyReference && reference != null) valueOf(reference)?.values else null
    return all ?: listOf(source(text))
}

/** The values in a [text] with commas. A list in it gives each of its values. Null if the values make it too long. */
internal fun Interpolation.list(text: String): List<String>? =
    if (referencesIn(text).any { it.name in variables }) {
        replaceOrNull(text, ValueFormat.CSV)?.run { split(',').map { it.trim() }.filter { it.isNotEmpty() } }
    } else {
        listOf(text)
    }

private fun Interpolation.written(
    text: String,
    writer: TextWriter,
): String = if (write(text, writer)) writer.toString() else text

// The text stays as it is if the values make it too long.
private fun Interpolation.replace(
    text: String,
    default: ValueFormat,
): String = replaceOrNull(text, default) ?: text
