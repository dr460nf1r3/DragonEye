package org.dr460nf1r3.dragoneye.core.transform.standard

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue
import org.dr460nf1r3.dragoneye.core.dashboard.fields.calculationOf
import org.dr460nf1r3.dragoneye.core.dashboard.fields.matches
import org.dr460nf1r3.dragoneye.core.dashboard.fields.reduced
import org.dr460nf1r3.dragoneye.core.dashboard.fields.sourceName
import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation
import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation.Standard
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.StepReader
import org.dr460nf1r3.dragoneye.core.transform.naming
import org.dr460nf1r3.dragoneye.core.transform.stepWith

private const val REDUCE_FIELDS = "reduceFields"
private const val REDUCER_LABEL = "reducer"

// The result of the others is a number, also for a field with times.
private val PLACES = setOf(Standard.FIRST, Standard.FIRST_NOT_NULL, Standard.LAST, Standard.LAST_NOT_NULL)

private typealias FieldFilter = (Field, Frame) -> Boolean

/**
 * One value for each calculation takes the place of all values of a field.
 * Ported from packages/grafana-data/src/transformations/transformers/reduce.ts of Grafana 13.4.0 (Apache-2.0).
 */
@Serializable
private data class ReduceOptions(
    val reducers: List<String> = listOf("max"),
    val fields: JsonObject? = null,
    val mode: String? = null,
    @SerialName("includeTimeField") val isTimeIncluded: Boolean = false,
    @SerialName("labelsToFields") val areLabelsFields: Boolean = false,
    val refId: String? = null,
)

internal val REDUCE: StepReader =
    stepWith<ReduceOptions> { frames, _ ->
        when {
            reducers.isEmpty() -> frames.withStaticRefId(refId)
            frames.isEmpty() -> frames
            mode == REDUCE_FIELDS -> frames.mapNotNull { reducedFields(it, filterIn(frames)) }
            else -> listOf(rows(frames))
        }
    }

private fun ReduceOptions.filterIn(frames: List<Frame>): FieldFilter {
    val matcher = fields?.let(::fieldMatcherOf)
    val hasTime = isTimeIncluded && mode == REDUCE_FIELDS
    return { field, frame -> matcher?.matches(field, frame, frames) ?: (hasTime || field.column !is Column.Times) }
}

private fun ReduceOptions.calculations(): List<Calculation> = reducers.mapNotNull(::calculationOf)

private fun ReduceOptions.rows(frames: List<Frame>): Frame {
    val isIncluded = filterIn(frames)
    val rows = frames.flatMap { frame -> frame.fields.filter { isIncluded(it, frame) }.map { frame to it } }
    val names = rows.map { (frame, field) -> if (areLabelsFields) field.name else sourceName(field, frame, frames) }
    val labels = if (areLabelsFields) labelNamesOf(frames) else emptyList()
    val labelFields =
        labels.map { label -> resultField(label, Column.Texts(rows.map { (_, field) -> field.labels[label] })) }
    val results =
        calculations().map { calculation ->
            val cells = rows.map { (_, field) -> field.column.reduced(calculation).orNotANumber() }
            resultField(calculation.naming().name, columnOfResults(cells))
        }
    return Frame(
        refId = refId ?: dynamicRefId("reduce", frames),
        name = null,
        fields = listOf(resultField("Field", Column.Texts(names))) + labelFields + results,
        type = frames.first().type,
    )
}

private fun labelNamesOf(frames: List<Frame>): List<String> =
    frames
        .asSequence()
        .flatMap { it.fields }
        .flatMap { it.labels.keys }
        .distinct()
        .toList()

// A row without a result says so, and a gap would look like a row that is not complete.
private fun CellValue.orNotANumber(): CellValue = if (this == CellValue.Missing) CellValue.Number(Double.NaN) else this

private fun resultField(
    name: String,
    column: Column,
) = Field(name = name, labels = emptyMap(), displayName = null, column = column)

private fun ReduceOptions.reducedFields(
    frame: Frame,
    isIncluded: FieldFilter,
): Frame? {
    val calculations = calculations()
    val reduced =
        frame.fields.filter { isIncluded(it, frame) }.flatMap { field ->
            calculations.map { calculation ->
                val label = if (calculations.size > 1) mapOf(REDUCER_LABEL to calculation.naming().name) else emptyMap()
                field.copy(labels = field.labels + label, column = field.column.reducedCell(calculation))
            }
        }
    return if (reduced.isEmpty()) null else frame.copy(fields = reduced)
}

private fun Column.reducedCell(calculation: Calculation): Column {
    val source = if (this is Column.Times && calculation !in PLACES) Column.Numbers(numericCells()) else this
    return reducedColumn(parts = listOf(source), id = calculation.naming().id, source = source)
}
