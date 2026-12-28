package org.dr460nf1r3.dragoneye.core.diagram.trace

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

internal fun List<JsonObject>.attributes(): List<Attribute> =
    filter { "key" in it }.map { Attribute(name = it.text("key"), value = it.text("value")) }

internal fun JsonObject.text(name: String): String = get(name)?.asText().orEmpty()

internal fun JsonElement.asText(): String =
    when (this) {
        is JsonNull -> ""
        is JsonPrimitive -> contentOrNull.orEmpty()
        is JsonArray, is JsonObject -> toString()
    }

/** The elements of a list that is a text in a frame. Another text has none. */
internal fun elementsOf(text: String): List<JsonElement> {
    if (text.isEmpty()) return emptyList()
    return try {
        (Json.parseToJsonElement(text) as? JsonArray).orEmpty()
    } catch (_: SerializationException) {
        emptyList()
    }
}
