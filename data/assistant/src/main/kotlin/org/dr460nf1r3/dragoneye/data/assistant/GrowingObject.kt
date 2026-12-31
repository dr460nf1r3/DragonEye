package org.dr460nf1r3.dragoneye.data.assistant

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * A part of an answer that arrives in pieces. It also keeps the fields that the app does not know, because the model
 * needs them in the next request.
 */
internal class GrowingObject {
    private val texts = mutableMapOf<String, StringBuilder>()
    private val others = mutableMapOf<String, JsonElement>()

    /** Adds to each text and each list. Another value replaces the one before. */
    fun add(piece: Map<String, JsonElement>) {
        piece.forEach { (name, value) ->
            when {
                value is JsonNull -> Unit
                value is JsonPrimitive && value.isString -> texts.getOrPut(name, ::StringBuilder).append(value.content)
                value is JsonArray -> others[name] = JsonArray((others[name] as? JsonArray).orEmpty() + value)
                else -> others[name] = value
            }
        }
    }

    /** For a field that some servers repeat in each piece. */
    fun addOnce(piece: Map<String, JsonElement>) = add(piece.filterKeys { it !in texts && it !in others })

    fun text(name: String): String = texts[name]?.toString().orEmpty()

    fun toJson(): JsonObject = JsonObject(others + texts.mapValues { (_, text) -> JsonPrimitive(text.toString()) })
}
