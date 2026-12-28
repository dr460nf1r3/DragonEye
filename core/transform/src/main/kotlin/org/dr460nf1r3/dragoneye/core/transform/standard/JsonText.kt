package org.dr460nf1r3.dragoneye.core.transform.standard

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.JsonUnquotedLiteral
import kotlinx.serialization.json.doubleOrNull
import org.dr460nf1r3.dragoneye.core.dashboard.fields.plainNumber

private val LITERALS = setOf("true", "false", "null")

/** The value that a text with JSON has, or null if the text is not JSON. An object and a list stay JSON. */
internal fun valueOfJson(text: String): String? = parsedJson(text)?.plainText()

internal fun parsedJson(text: String): JsonElement? =
    try {
        Json.parseToJsonElement(text).takeIf(JsonElement::isStrict)
    } catch (_: SerializationException) {
        null
    }

/** Null for the value `null`. A number is as short as JavaScript writes it. */
internal fun JsonElement.plainText(): String? =
    when (this) {
        JsonNull -> null
        is JsonPrimitive -> if (isString) content else shortestPrimitive().content
        is JsonArray, is JsonObject -> shortest().toString()
    }

// The parser also accepts a word without quotes.
private fun JsonElement.isStrict(): Boolean =
    when (this) {
        is JsonArray -> all(JsonElement::isStrict)
        is JsonObject -> values.all(JsonElement::isStrict)
        is JsonPrimitive -> isString || content in LITERALS || doubleOrNull != null
    }

private fun JsonElement.shortest(): JsonElement =
    when (this) {
        is JsonArray -> JsonArray(map(JsonElement::shortest))
        is JsonObject -> JsonObject(mapValues { (_, value) -> value.shortest() })
        is JsonPrimitive -> shortestPrimitive()
    }

private fun JsonPrimitive.shortestPrimitive(): JsonPrimitive =
    doubleOrNull?.takeUnless { isString }?.let(::numberLiteral) ?: this

@OptIn(ExperimentalSerializationApi::class)
private fun numberLiteral(number: Double): JsonPrimitive = JsonUnquotedLiteral(plainNumber(number))
