package org.dr460nf1r3.dragoneye.core.transform.standard

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import org.dr460nf1r3.dragoneye.core.dashboard.fields.sourceName
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.rows

private const val BY_NAME = "byName"
private const val BY_TYPE = "byType"

/** One side of an operation: a [fixed] number, or the field that the matcher finds. */
internal data class BinarySide(
    val fixed: String? = null,
    val matcherId: String? = null,
    val target: String? = null,
) {
    val text: String get() = target ?: fixed.orEmpty()
    val type: String? get() = target.takeIf { matcherId == BY_TYPE }
}

/** The values in each row. Null if the side is neither a field of the frame nor a number. */
internal fun BinarySide.valuesIn(
    frame: Frame,
    frames: List<Frame>,
): List<Double>? {
    val field = frame.fields.find { matcherId == BY_NAME && sourceName(it, frame, frames) == target.orEmpty() }
    val number = leadingNumber(fixed ?: target.orEmpty())
    return field?.run { column.operands() } ?: number?.let { value -> List(frame.rows) { value } }
}

/**
 * A text is the name of a field or a number. If a field has the number as its name, it is the field.
 * Ported from packages/grafana-data/src/transformations/transformers/calculateField.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun JsonElement?.asSide(fieldNames: Set<String>): BinarySide =
    when (this) {
        is JsonObject -> {
            val matcher = this["matcher"] as? JsonObject
            BinarySide(fixed = text("fixed"), matcherId = matcher?.text("id"), target = matcher?.text("options"))
        }

        is JsonPrimitive -> {
            contentOrNull.orEmpty().asSide(fieldNames)
        }

        is JsonArray, null -> {
            "".asSide(fieldNames)
        }
    }

private fun String.asSide(fieldNames: Set<String>): BinarySide =
    if (scriptNumber(this).isNaN() || this in fieldNames) {
        BinarySide(matcherId = BY_NAME, target = this)
    } else {
        BinarySide(fixed = this)
    }

private fun JsonObject.text(name: String): String? = (this[name] as? JsonPrimitive)?.contentOrNull
