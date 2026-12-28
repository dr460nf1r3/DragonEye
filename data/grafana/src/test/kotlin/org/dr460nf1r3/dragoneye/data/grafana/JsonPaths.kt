package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** The places of all values below this one, and of the objects and lists around them. */
internal fun JsonElement.paths(): List<List<String>> =
    when (this) {
        is JsonObject -> entries.flatMap { (name, value) -> value.placesBelow(name) }
        is JsonArray -> flatMapIndexed { index, value -> value.placesBelow("$index") }
        is JsonPrimitive -> emptyList()
    }

private fun JsonElement.placesBelow(name: String) = listOf(listOf(name)) + paths().map { listOf(name) + it }

internal fun JsonElement.valueAt(path: List<String>): JsonElement =
    path.fold(this) { value, name ->
        if (value is JsonArray) value[name.toInt()] else (value as JsonObject).getValue(name)
    }

internal fun JsonElement.with(
    path: List<String>,
    changed: JsonElement,
): JsonElement {
    if (path.isEmpty()) return changed
    val rest = path.drop(1)
    val next = valueAt(path.take(1)).with(rest, changed)
    return when (this) {
        is JsonObject -> JsonObject(plus(path.first() to next))
        is JsonArray -> JsonArray(mapIndexed { index, value -> if ("$index" == path.first()) next else value })
        is JsonPrimitive -> this
    }
}
