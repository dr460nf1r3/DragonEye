package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull

// Grafana stores a dashboard as the editor or a script wrote it, so any option can be missing or have another type.
// These functions count such an option as not set, and one bad option does not make the dashboard unreadable.

internal fun JsonObject.text(name: String): String? = (get(name) as? JsonPrimitive)?.contentOrNull

/** Grafana writes an empty text for an option that the user cleared. */
internal fun JsonObject.filledText(name: String): String? = text(name)?.takeIf { it.isNotBlank() }

internal fun JsonObject.number(name: String): Double? = (get(name) as? JsonPrimitive)?.doubleOrNull

internal fun JsonObject.whole(name: String): Int? = number(name)?.toInt()

internal fun JsonObject.flag(name: String): Boolean? = (get(name) as? JsonPrimitive)?.booleanOrNull

internal fun JsonObject.group(name: String): JsonObject = get(name) as? JsonObject ?: JsonObject(emptyMap())

internal fun JsonObject.groups(name: String): List<JsonObject> =
    (get(name) as? JsonArray).orEmpty().filterIsInstance<JsonObject>()

/** Reads a list of texts, or a single text as a list of one. */
internal fun JsonObject.texts(name: String): List<String> {
    val element = get(name)
    val items = element as? JsonArray ?: listOfNotNull(element)
    return items.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
}
