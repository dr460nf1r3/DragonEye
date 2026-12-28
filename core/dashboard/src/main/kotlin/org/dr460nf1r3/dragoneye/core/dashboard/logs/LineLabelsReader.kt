package org.dr460nf1r3.dragoneye.core.dashboard.logs

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.dr460nf1r3.dragoneye.core.logs.LogStream

private const val METADATA = "S"
private const val PARSED = "P"

/** Reads the JSON objects with the labels and with their types. Most lines have the same labels as another line. */
internal class LineLabelsReader(
    private val shared: Map<String, String>,
) {
    private val read = mutableMapOf<Pair<String?, String?>, Groups>()

    /** The labels of the whole frame count if the line has no own [labels]. */
    fun read(
        labels: String?,
        types: String?,
    ): Groups =
        read.getOrPut(labels to types) {
            val values = labels?.let(::textsIn) ?: shared
            val typeOf = types?.let(::textsIn).orEmpty()
            Groups(
                stream = LogStream(values.filterKeys { typeOf[it] != METADATA && typeOf[it] != PARSED }),
                metadata = values.filterKeys { typeOf[it] == METADATA },
                parsed = values.filterKeys { typeOf[it] == PARSED },
            )
        }

    /** The labels of one line in their three groups. */
    data class Groups(
        val stream: LogStream,
        val metadata: Map<String, String>,
        val parsed: Map<String, String>,
    )
}

private fun textsIn(json: String): Map<String, String> =
    objectIn(json).mapValues { (_, value) -> if (value is JsonPrimitive) value.content else value.toString() }

private fun objectIn(json: String): JsonObject =
    try {
        Json.parseToJsonElement(json) as? JsonObject ?: JsonObject(emptyMap())
    } catch (_: SerializationException) {
        JsonObject(emptyMap())
    }
