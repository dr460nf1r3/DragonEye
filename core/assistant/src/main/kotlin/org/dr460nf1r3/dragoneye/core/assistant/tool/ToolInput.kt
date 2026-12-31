package org.dr460nf1r3.dragoneye.core.assistant.tool

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.isPermitted
import org.dr460nf1r3.dragoneye.core.alerts.toLabelMatcher
import org.dr460nf1r3.dragoneye.core.model.isNestedTooDeep
import org.dr460nf1r3.dragoneye.core.model.limited

private const val LONGEST_INPUT = 20_000
private const val LONGEST_REASON = 500

/** Reads what the model wrote. A compatible server can send anything, so each difference to the schema is an error. */
internal fun <T> readInput(
    serializer: KSerializer<T>,
    text: String,
): T =
    try {
        if (text.length > LONGEST_INPUT || isNestedTooDeep(text)) fail("The input is too long.")
        Json.decodeFromString(serializer, text.ifBlank { "{}" })
    } catch (error: SerializationException) {
        fail("The input does not match the schema of the tool: ${limited(error.message.orEmpty(), LONGEST_REASON)}")
    }

/** The matchers in the notation of Alertmanager. */
internal fun matchersIn(texts: List<String>): List<LabelMatcher> {
    val matchers =
        texts.map { it.toLabelMatcher() ?: fail("`$it` is no matcher. Write one such as `job=\"node\"`.") }
    if (!matchers.isPermitted()) fail("These are too many matchers, or a regular expression is too large.")
    return matchers
}
