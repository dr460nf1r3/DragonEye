package org.dr460nf1r3.dragoneye.core.model

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

// The text form of a value and most readers of one use the stack for each level, so a deep text would end the app.
private const val DEEPEST_NESTING = 100

/** Null if the [text] of a server is not JSON or is nested too deep. A word without quotes also counts as a value. */
public fun jsonIn(text: String): JsonElement? =
    try {
        if (isNestedTooDeep(text)) null else Json.parseToJsonElement(text)
    } catch (_: SerializationException) {
        null
    }

public fun isNestedTooDeep(text: String): Boolean {
    var depth = 0
    var isInText = false
    var index = 0
    while (index < text.length && depth <= DEEPEST_NESTING) {
        when (text[index]) {
            '\\' -> index++
            '"' -> isInText = !isInText
            '{', '[' -> if (!isInText) depth++
            '}', ']' -> if (!isInText) depth--
        }
        index++
    }
    return depth > DEEPEST_NESTING
}
