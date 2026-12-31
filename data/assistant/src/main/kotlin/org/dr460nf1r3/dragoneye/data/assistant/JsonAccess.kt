package org.dr460nf1r3.dragoneye.data.assistant

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.longOrNull
import org.dr460nf1r3.dragoneye.core.model.jsonIn

/** A null value leaves the field out. */
internal fun jsonOf(vararg fields: Pair<String, Any?>): JsonObject =
    JsonObject(fields.mapNotNull { (name, value) -> value?.let { name to elementOf(it) } }.toMap())

private fun elementOf(value: Any): JsonElement =
    when (value) {
        is JsonElement -> value
        is Boolean -> JsonPrimitive(value)
        is Number -> JsonPrimitive(value)
        is List<*> -> JsonArray(value.filterNotNull().map(::elementOf))
        else -> JsonPrimitive("$value")
    }

/** Null if the text is no JSON object, or if it is nested so deep that it could end the app. */
internal fun String.toJsonObject(): JsonObject? = jsonIn(this) as? JsonObject

internal fun JsonObject.text(name: String): String? = (this[name] as? JsonPrimitive)?.takeIf { it.isString }?.content

internal fun JsonObject.number(name: String): Long? = (this[name] as? JsonPrimitive)?.longOrNull

internal fun JsonObject.child(name: String): JsonObject? = this[name] as? JsonObject

internal fun JsonObject.children(name: String): List<JsonObject> =
    (this[name] as? JsonArray).orEmpty().filterIsInstance<JsonObject>()

internal fun JsonObject.with(vararg changes: Pair<String, JsonElement>): JsonObject = JsonObject(this + changes)
