package org.dr460nf1r3.dragoneye.core.logs.line

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.dr460nf1r3.dragoneye.core.model.jsonIn

// Each value repeats the path to it, so a long path in front of many values would fill the memory.
private const val LONGEST_PATH = 100

/** Null if the [line] is not a JSON object. The name of a nested value is its path, for example `http.request.id`. */
internal fun jsonFields(line: String): List<LineField>? =
    objectIn(line)?.let { json -> buildList { json.forEach { (name, value) -> addFields(name, value) } } }

private fun objectIn(line: String): JsonObject? =
    if (line.trimStart().startsWith('{')) jsonIn(line) as? JsonObject else null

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
