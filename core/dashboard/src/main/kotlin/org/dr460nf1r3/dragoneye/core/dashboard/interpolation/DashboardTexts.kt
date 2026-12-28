package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent

/**
 * For a PromQL or a LogQL expression. The data source of Grafana puts the values into it in the browser, so the app
 * must do it too.
 */
internal fun Interpolation.expression(
    text: String,
    isLogQl: Boolean = false,
): String =
    partsOf(text).joinToString("") { part ->
        replace(part.text) { value -> if (isLogQl) lokiText(value, part.form) else promqlText(value, part.form) }
    }

/** For the other texts of a query, which have no default format of the data source. */
internal fun Interpolation.plain(text: String): String = replace(text, ValueFormat.GLOB)

/**
 * For the address of a link of a panel or a field. The signs between the parts of an address stay, as in `uriencode`.
 * Grafana uses [plain] for the links of a dashboard.
 */
internal fun Interpolation.address(text: String): String = replace(text, ValueFormat.URIENCODE)

/** For a text that the user reads. */
internal fun Interpolation.label(text: String): String = replace(text, ValueFormat.TEXT)

/**
 * For the text of a text panel. The screen reads Markdown and HTML, where a value must not become markup. Grafana
 * writes the values here and not the texts of the options.
 */
internal fun Interpolation.content(text: PanelContent.Text): String =
    replace(text.content, if (text.format == PanelContent.Text.Format.CODE) ValueFormat.RAW else ValueFormat.HTML)

/** For a regular expression of the dashboard itself. */
internal fun Interpolation.regex(text: String): String = replace(text, ValueFormat.REGEX)

/** For the UID of a data source. A query has one data source, so the first one of a list counts. */
internal fun Interpolation.source(text: String): String =
    replaceReferences(text) { reference -> valuesOf(reference)?.firstOrNull() }

/** All sources that the [text] stands for. A variable of a dashboard can ask several ones. */
internal fun Interpolation.sources(text: String): List<String> {
    val isOnlyReference = replaceReferences(text) { "" }.isEmpty()
    val reference = referencesIn(text).singleOrNull()
    val all = if (isOnlyReference && reference != null) valuesOf(reference) else null
    return all ?: listOf(source(text))
}

/** The values in a [text] with commas. A list in it gives each of its values. */
internal fun Interpolation.list(text: String): List<String> =
    if (referencesIn(text).any { it.name in variables }) {
        replace(text, ValueFormat.CSV)
            .split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    } else {
        listOf(text)
    }
