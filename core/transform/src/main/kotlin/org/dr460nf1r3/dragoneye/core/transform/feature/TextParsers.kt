package org.dr460nf1r3.dragoneye.core.transform.feature

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.dr460nf1r3.dragoneye.core.model.jsonIn

private const val HEX_SIGN = 'x'
private const val JSON_STARTS = "{[\"-tfn"
private val WORDS = setOf("true", "false")
private val ONE = JsonPrimitive(1)

/** Reads the parts of a text. Null means that the text has none. A `SerializationException` means the same. */
internal typealias TextParser = (String) -> JsonElement?

/**
 * Null for a format that Grafana does not have. The automatic one never gets to the delimiter and the regular
 * expression, because the pairs of keys and values accept each text.
 *
 * Ported from public/app/features/transformers/extractFields/fieldExtractors.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun parserOf(options: ExtractFieldsOptions): TextParser? =
    when (options.format ?: "auto") {
        "json" -> ::parsedJson
        "kvp" -> ::parsedPairs
        "auto" -> ::parsedAutomatically
        "delimiter" -> delimiterParser(options.delimiter)
        "regexp" -> groupParser(options.regExp.orEmpty())
        else -> null
    }

private fun parsedAutomatically(text: String): JsonElement {
    val json =
        try {
            if (canBeJson(text)) parsedJson(text) else null
        } catch (_: SerializationException) {
            null
        }
    return json.takeIf { it != JsonNull } ?: parsedPairs(text)
}

// Most lines of a log are not JSON. Their first sign says it, and an exception for each of them would be slow.
private fun canBeJson(text: String): Boolean =
    text.trimStart().firstOrNull()?.let { it.isDigit() || it in JSON_STARTS } == true

private fun parsedPairs(text: String): JsonElement =
    JsonObject(KeyValueReader(text).read().mapValues { JsonPrimitive(it.value) })

private fun delimiterParser(delimiter: String): TextParser {
    val separator = Regex("""[ \t\r\n]*${Regex.escape(delimiter)}[ \t\r\n]*""")
    return { text -> JsonObject(text.trim().split(separator).associateWith { ONE }) }
}

// The library accepts a word without quotes as a value, which JavaScript does not.
private fun parsedJson(text: String): JsonElement {
    val root = jsonIn(text) ?: throw SerializationException("The text is not JSON.")
    check(root)
    return root
}

private fun check(element: JsonElement) {
    when (element) {
        is JsonObject -> element.values.forEach(::check)
        is JsonArray -> element.forEach(::check)
        is JsonPrimitive -> if (isWord(element)) throw SerializationException("A text has no quotes.")
    }
}

private fun isWord(element: JsonElement): Boolean =
    element is JsonPrimitive && !element.isString && element != JsonNull && element.content !in WORDS &&
        !isJsonNumber(element.content)

private fun isJsonNumber(text: String): Boolean =
    text.last().isDigit() && (text.first().isDigit() || text.first() == '-') &&
        !text.contains(HEX_SIGN, ignoreCase = true) &&
        text.toDoubleOrNull() != null
