package org.dr460nf1r3.dragoneye.core.logs.line

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

// Each value repeats the path to it, so a long path in front of many values would fill the memory.
private const val LONGEST_PATH = 100

/** Null if the [line] is not a JSON object. The name of a nested value is its path, for example `http.request.id`. */
internal fun jsonFields(line: String): List<LineField>? =
    objectIn(line)?.let { json -> buildList { json.forEach { (name, value) -> addFields(name, value) } } }

// The parser also refuses a line whose nesting is too deep for the stack.
private fun objectIn(line: String): JsonObject? =
    try {
        if (line.trimStart().startsWith('{')) Json.parseToJsonElement(line) as? JsonObject else null
    } catch (_: SerializationException) {
        null
    }

private fun MutableList<LineField>.addFields(
    path: String,
    value: JsonElement,
) {
    if (value is JsonObject && value.isNotEmpty() && path.length <= LONGEST_PATH) {
        value.forEach { (name, inner) -> addFields("$path.$name", inner) }
    } else {
        add(LineField(name = path, value = if (value is JsonPrimitive) value.content else value.toString()))
    }
}
