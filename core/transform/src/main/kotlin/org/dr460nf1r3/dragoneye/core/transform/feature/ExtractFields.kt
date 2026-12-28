package org.dr460nf1r3.dragoneye.core.transform.feature

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.dr460nf1r3.dragoneye.core.dashboard.fields.sourceName
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.StepReader
import org.dr460nf1r3.dragoneye.core.transform.TransformationProblem
import org.dr460nf1r3.dragoneye.core.transform.checkSize
import org.dr460nf1r3.dragoneye.core.transform.stepWith

private const val JSON = "json"
private val NOT_FOUND = JsonPrimitive("Not Found")
private val NOTHING = JsonObject(emptyMap())

/**
 * Makes fields of the parts of a text.
 * Ported from public/app/features/transformers/extractFields/extractFields.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal val EXTRACT_FIELDS: StepReader =
    stepWith<ExtractFieldsOptions> { frames, _ ->
        val parser = lazy { parserOf(this) ?: throw TransformationProblem("unknown extractor") }
        frames.map { frame ->
            val field = frame.fieldNamed(source)
            if (field == null) frame else withParts(frame, partsOf(field.column, parser.value))
        }
    }

private fun Frame.fieldNamed(name: String?): Field? =
    if (name.isNullOrEmpty()) null else fields.find { it.name == name || sourceName(it, this, listOf(this)) == name }

// The values of each new field by the row. The order of the fields is the one in which the rows have them.
private fun ExtractFieldsOptions.partsOf(
    source: Column,
    parser: TextParser,
): Map<String, List<JsonElement?>> {
    val paths = jsonPaths.filter { format == JSON && it.path.isNotEmpty() }.map { it.name to JsonPath(it.path) }
    val texts = (source as? Column.Texts)?.values.orEmpty()
    val parts = LinkedHashMap<String, Array<JsonElement?>>()
    texts.forEachIndexed { row, text ->
        val read = text?.let { parsed(it, parser) } ?: JsonNull
        entriesOf(read, paths).forEach { (name, value) ->
            val values =
                parts.getOrPut(name) {
                    checkSize(rows = texts.size.toLong(), columns = parts.size + 1)
                    arrayOfNulls(texts.size)
                }
            values[row] = value
        }
    }
    return parts.mapValues { (_, values) -> values.asList() }
}

private val ExtractFieldsOptions.Path.name: String get() = alias.orEmpty().ifEmpty { path }

private fun parsed(
    text: String,
    parser: TextParser,
): JsonElement? =
    try {
        parser(text)
    } catch (_: SerializationException) {
        NOTHING
    }

private fun entriesOf(
    read: JsonElement,
    paths: List<Pair<String, JsonPath>>,
): List<Pair<String, JsonElement>> =
    if (paths.isEmpty() || read == JsonNull) {
        read.entries()
    } else {
        paths.map { (name, path) -> name to (path.find(read) ?: NOT_FOUND) }
    }

private fun ExtractFieldsOptions.withParts(
    frame: Frame,
    parts: Map<String, List<JsonElement?>>,
): Frame {
    val time = if (isTimeKept) frame.fieldNamed("Time") ?: frame.fieldNamed("time") else null
    val kept = if (isReplacing) emptyList() else frame.fields
    val taken = (kept + listOfNotNull(time)).mapTo(mutableSetOf()) { it.name }
    val fields =
        parts.map { (name, values) ->
            val numbered = generateSequence(1) { it + 1 }.map { "$name $it" }
            val unique = (sequenceOf(name) + numbered).first(taken::add)
            Field(name = unique, labels = emptyMap(), displayName = null, column = jsonColumn(values))
        }
    return frame.copy(fields = kept + listOfNotNull(time) + fields)
}
