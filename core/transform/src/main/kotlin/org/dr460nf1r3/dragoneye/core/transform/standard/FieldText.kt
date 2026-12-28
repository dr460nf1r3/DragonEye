package org.dr460nf1r3.dragoneye.core.transform.standard

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import org.dr460nf1r3.dragoneye.core.dashboard.fields.cells
import org.dr460nf1r3.dragoneye.core.dashboard.fields.plainText
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field

private const val MISSING = "null"

/**
 * The values as texts. A text that is a list in JSON has [joinWith] between its values.
 * Ported from packages/grafana-data/src/transformations/transformers/convertFieldType.ts of
 * Grafana 13.4.0 (Apache-2.0).
 */
internal fun Field.asText(
    format: TimeFormat,
    joinWith: String,
): Field {
    val texts =
        when (val cells = column) {
            is Column.Times -> cells.epochMilliseconds.map(format::textOf)
            is Column.Texts -> cells.values.map { textInScript(it, joinWith) }
            is Column.Numbers, is Column.Booleans -> cells.cells().map { it.plainText() ?: MISSING }
            is Column.Nested -> null
        }
    return if (texts == null) this else copy(column = Column.Texts(texts))
}

// Grafana writes a text as JSON. An object arrives here as a text already, so it gets no quotes.
private fun textInScript(
    text: String?,
    joinWith: String,
): String {
    val value = text?.takeIf { it.startsWith('[') || it.startsWith('{') }?.let(::parsedJson)
    return when {
        text == null -> MISSING
        value is JsonArray && joinWith.isNotEmpty() -> value.joinToString(joinWith) { it.plainText().orEmpty() }
        value != null -> text
        else -> JsonPrimitive(text).toString()
    }
}
