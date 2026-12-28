package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** The same object after a [change] of each text in it, but not of the names. */
internal fun JsonObject.withTexts(change: (String) -> String): JsonObject =
    JsonObject(mapValues { (_, value) -> value.changed(change) })

/** Each text in the element, but not the names. */
internal fun JsonElement.texts(): Sequence<String> =
    when (this) {
        is JsonObject -> values.asSequence().flatMap { it.texts() }
        is JsonArray -> asSequence().flatMap { it.texts() }
        is JsonPrimitive -> if (isString) sequenceOf(content) else emptySequence()
    }

private fun JsonElement.changed(change: (String) -> String): JsonElement =
    when (this) {
        is JsonObject -> withTexts(change)
        is JsonArray -> JsonArray(map { it.changed(change) })
        is JsonPrimitive -> if (isString) JsonPrimitive(change(content)) else this
    }
