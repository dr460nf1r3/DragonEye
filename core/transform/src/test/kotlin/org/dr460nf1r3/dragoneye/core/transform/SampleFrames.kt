package org.dr460nf1r3.dragoneye.core.transform

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.PanelTransformer.Zones
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.Transformation
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import java.time.ZoneOffset

internal val UTC_ZONES = Zones(panel = ZoneOffset.UTC, device = ZoneOffset.UTC)

internal fun numbers(
    name: String,
    vararg values: Number?,
): Field = fieldOf(name, Column.Numbers(values.map { it?.toDouble() }))

internal fun times(
    name: String,
    vararg values: Number?,
): Field = fieldOf(name, Column.Times(values.map { it?.toLong() }))

internal fun texts(
    name: String,
    vararg values: String?,
): Field = fieldOf(name, Column.Texts(values.toList()))

internal fun flags(
    name: String,
    values: List<Boolean?>,
): Field = fieldOf(name, Column.Booleans(values))

internal fun fieldOf(
    name: String,
    column: Column,
): Field = Field(name = name, labels = emptyMap(), displayName = null, column = column)

internal fun Field.labeled(vararg labels: Pair<String, String>): Field = copy(labels = labels.toMap())

internal fun Field.shownAs(displayName: String): Field = copy(options = options.copy(displayName = displayName))

internal fun frameOf(
    vararg fields: Field,
    name: String? = null,
    refId: String = "A",
): Frame = Frame(refId = refId, name = name, fields = fields.toList())

/** Runs one transformation of the app with its [options] as a dashboard has them. */
internal fun List<Frame>.after(
    id: String,
    options: String = "{}",
    zones: Zones = UTC_ZONES,
): List<Frame> =
    when (val outcome = outcomeOf(id, options, zones)) {
        is Outcome.Success -> outcome.value.also { assertSupported(it) }.frames
        is Outcome.Failure -> throw AssertionError("$id failed: ${outcome.error}")
    }

/** The reason of a transformation that must fail. */
internal fun List<Frame>.problemOf(
    id: String,
    options: String = "{}",
): String? = ((outcomeOf(id, options, UTC_ZONES) as Outcome.Failure).error as StackError.TransformationFailed).reason

private fun assertSupported(data: PanelData) {
    if (data.unsupportedTransformations.isNotEmpty()) throw AssertionError("not supported")
}

private fun List<Frame>.outcomeOf(
    id: String,
    options: String,
    zones: Zones,
): Outcome<PanelData> =
    panelTransformer().transform(
        data = PanelData(frames = this, errors = emptyMap()),
        transformations = listOf(Transformation(id = id, options = Json.parseToJsonElement(options).jsonObject)),
        zones = zones,
    )
