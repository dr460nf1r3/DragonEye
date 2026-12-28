package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.then

private val FRAME_TYPES =
    mapOf(
        "timeseries-wide" to Frame.Type.TIME_SERIES_WIDE,
        "timeseries-long" to Frame.Type.TIME_SERIES_LONG,
        "timeseries-many" to Frame.Type.TIME_SERIES_MULTI,
        "timeseries-multi" to Frame.Type.TIME_SERIES_MULTI,
        "heatmap-rows" to Frame.Type.HEATMAP_ROWS,
        "heatmap-cells" to Frame.Type.HEATMAP_CELLS,
        "histogram" to Frame.Type.HISTOGRAM,
        "log-lines" to Frame.Type.LOG_LINES,
    )

// A single long column would fill all the others with missing values.
private const val MAX_CELLS = 5_000_000L

private val SHOWN_TYPES = mapOf("logs" to Frame.Type.LOG_LINES, "trace" to Frame.Type.SPANS)

/**
 * A column that is shorter than the longest one gets missing values.
 * Ported from `packages/grafana-data/src/dataframe/DataFrameJSON.ts` of Grafana 13.4.0 (Apache-2.0).
 */
internal fun frameOf(
    refId: String,
    frame: FrameJson,
): Outcome<Frame> {
    val fields = frame.schema.fields
    val columns = frame.data.values.ifEmpty { fields.map { emptyList() } }
    val length = columns.maxOfOrNull { it.size } ?: 0
    return if (columns.size < fields.size) {
        malformed("$refId has ${fields.size} fields and ${columns.size} columns")
    } else if (length.toLong() * fields.size > MAX_CELLS) {
        Outcome.Failure(StackError.TooManyRows((MAX_CELLS / fields.size).toInt()))
    } else {
        filledFrame(refId = refId, frame = frame, columns = columns, length = length)
    }
}

private fun filledFrame(
    refId: String,
    frame: FrameJson,
    columns: List<List<JsonElement>>,
    length: Int,
): Outcome<Frame> {
    val fields = frame.schema.fields
    val read =
        fields.indices.toList().thenAll { index ->
            val values = List(length) { row -> columns[index].getOrNull(row) ?: JsonNull }
            fieldOf(
                field = fields[index],
                values = values,
                entities = frame.data.entities?.getOrNull(index),
                enumeration = frame.data.enums?.getOrNull(index) ?: fields[index].enumeration,
            )
        }
    val type = typeOf(frame.schema.meta)
    return read.then { Outcome.Success(Frame(refId = refId, name = frame.schema.name, fields = it, type = type)) }
}

// Only Loki uses the type. The other data sources for logs and those for traces say how to show the frame.
private fun typeOf(meta: JsonObject?): Frame.Type? =
    FRAME_TYPES[meta?.text("type")] ?: SHOWN_TYPES[meta?.text("preferredVisualisationType")]

private fun fieldOf(
    field: FrameJson.FieldJson,
    values: List<JsonElement>,
    entities: FrameJson.Entities?,
    enumeration: List<String>?,
): Outcome<Field> {
    val column =
        if (enumeration == null) {
            columnOf(field.type, values, entities)
        } else {
            values.read { it.intOrNull }?.let { rows -> Column.Texts(rows.map(enumeration::textAt)) }
        }
    return if (column == null) {
        malformed("The field ${field.name} has a value that is not a ${field.type}")
    } else {
        Outcome.Success(
            Field(
                name = field.name,
                labels = field.labels.orEmpty(),
                displayName = field.config?.text("displayNameFromDS"),
                column = column,
                options = FieldRulesParser.optionsOf(field.config ?: JsonObject(emptyMap())),
            ),
        )
    }
}

private fun List<String>.textAt(index: Int?): String? = index?.let(::getOrNull)

private fun columnOf(
    type: String,
    values: List<JsonElement>,
    entities: FrameJson.Entities?,
): Column? =
    when (type) {
        "time" -> values.read { it.doubleOrNull?.toLong() }?.let(Column::Times)
        "number" -> values.read { it.doubleOrNull }?.let { Column.Numbers(it.with(entities)) }
        "boolean" -> values.read { it.booleanOrNull }?.let(Column::Booleans)
        else -> Column.Texts(values.map(::textOf))
    }

// Gives null if a value has the wrong type.
private fun <T> List<JsonElement>.read(convert: (JsonPrimitive) -> T?): List<T?>? {
    val result = map { element -> (element as? JsonPrimitive)?.let(convert) }
    val hasWrongType = indices.any { result[it] == null && this[it] !is JsonNull }
    return result.takeUnless { hasWrongType }
}

private fun List<Double?>.with(entities: FrameJson.Entities?): List<Double?> {
    if (entities == null) return this
    val special =
        entities.notNumbers.associateWith { Double.NaN } +
            entities.infinities.associateWith { Double.POSITIVE_INFINITY } +
            entities.negativeInfinities.associateWith { Double.NEGATIVE_INFINITY } +
            entities.missing.associateWith { null }
    return mapIndexed { row, value -> if (row in special) special[row] else value }
}

private fun textOf(element: JsonElement): String? =
    if (element is JsonPrimitive) element.contentOrNull else element.toString()
