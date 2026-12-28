package org.dr460nf1r3.dragoneye.core.logs.line

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

// Each value repeats the path to it, so a long path in front of many values would fill the memory.
private const val LONGEST_PATH = 100

// The parser and the text form of a value use the stack for each level, so a deep line would stop the app.
private const val DEEPEST_NESTING = 100

/** Null if the [line] is not a JSON object. The name of a nested value is its path, for example `http.request.id`. */
internal fun jsonFields(line: String): List<LineField>? =
    objectIn(line)?.let { json -> buildList { json.forEach { (name, value) -> addFields(name, value) } } }

private fun objectIn(line: String): JsonObject? =
    try {
        if (line.trimStart().startsWith('{') && !isTooDeep(line)) Json.parseToJsonElement(line) as? JsonObject else null
    } catch (_: SerializationException) {
        null
    }

private fun isTooDeep(line: String): Boolean {
    var depth = 0
    var isInText = false
    var index = 0
    while (index < line.length && depth <= DEEPEST_NESTING) {
        when (line[index]) {
            '\\' -> index++
            '"' -> isInText = !isInText
            '{', '[' -> if (!isInText) depth++
            '}', ']' -> if (!isInText) depth--
        }
        index++
    }
    return depth > DEEPEST_NESTING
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
