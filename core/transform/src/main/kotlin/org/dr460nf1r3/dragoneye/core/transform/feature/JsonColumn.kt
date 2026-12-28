package org.dr460nf1r3.dragoneye.core.transform.feature

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.dr460nf1r3.dragoneye.core.dashboard.fields.plainNumber
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column

private val TRUTHS = setOf("true", "false")

/** A column of numbers or of truths if all values are of this type, or else one of texts. */
internal fun jsonColumn(values: List<JsonElement?>): Column {
    val present = values.filter { it != null && it != JsonNull }
    return when {
        present.isEmpty() -> Column.Texts(values.map { null })
        present.all { it.isTruth() } -> Column.Booleans(values.map { value -> value?.text()?.let { it == "true" } })
        present.all { it.isNumber() } -> Column.Numbers(values.map { it.number() })
        else -> Column.Texts(values.map { it?.text() })
    }
}

/** The parts with their names. JavaScript puts the names that are a number first. */
internal fun JsonElement.entries(): List<Pair<String, JsonElement>> =
    when (this) {
        is JsonObject -> {
            val (numbers, names) = toList().partition { (name, _) -> name.isIndex() }
            if (numbers.isEmpty()) names else numbers.sortedBy { (name, _) -> name.toLong() } + names
        }

        is JsonArray -> {
            mapIndexed { index, value -> "$index" to value }
        }

        is JsonPrimitive -> {
            emptyList()
        }
    }

private fun String.isIndex(): Boolean = firstOrNull()?.isDigit() == true && toUIntOrNull()?.toString() == this

private fun JsonElement?.isTruth(): Boolean = this is JsonPrimitive && !isString && content in TRUTHS

private fun JsonElement?.isNumber(): Boolean = this is JsonPrimitive && !isString && content !in TRUTHS

private fun JsonElement?.number(): Double? =
    (this as? JsonPrimitive)?.takeIf { it != JsonNull }?.run { content.toDouble() }

private fun JsonElement.text(): String? =
    when {
        this == JsonNull -> null
        this !is JsonPrimitive -> toString()
        isNumber() -> plainNumber(content.toDouble())
        else -> content
    }
