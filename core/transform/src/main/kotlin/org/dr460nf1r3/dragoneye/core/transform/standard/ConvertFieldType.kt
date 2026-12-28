package org.dr460nf1r3.dragoneye.core.transform.standard

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.dashboard.PanelTransformer.Zones
import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue
import org.dr460nf1r3.dragoneye.core.dashboard.fields.cells
import org.dr460nf1r3.dragoneye.core.dashboard.fields.plainText
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher
import org.dr460nf1r3.dragoneye.core.transform.StepReader
import org.dr460nf1r3.dragoneye.core.transform.stepWith

/**
 * Several fields can get another type, one after the other. Ported from
 * packages/grafana-data/src/transformations/transformers/convertFieldType.ts of Grafana 13.4.0 (Apache-2.0).
 */
@Serializable
private data class ConversionOptions(
    val conversions: List<Conversion> = emptyList(),
) {
    @Serializable
    data class Conversion(
        val targetField: String = "",
        val destinationType: String? = null,
        val dateFormat: String? = null,
        val joinWith: String = "",
        val timezone: String = "",
        val enumConfig: EnumConfig = EnumConfig(),
    )

    @Serializable
    data class EnumConfig(
        val text: List<String?> = emptyList(),
    )
}

internal val CONVERT_FIELD_TYPE: StepReader =
    stepWith<ConversionOptions> { frames, zones ->
        conversions
            .filter { it.targetField.isNotEmpty() }
            .fold(frames) { changed, conversion ->
                changed.withChanged(Matcher.ByName(conversion.targetField)) { it.converted(conversion, zones) }
            }
    }

private fun Field.converted(
    conversion: ConversionOptions.Conversion,
    zones: Zones,
): Field {
    val zone = zoneOf(conversion.timezone, zones)
    return when (conversion.destinationType) {
        "time" -> copy(column = TimeReader(conversion.dateFormat, zone, zones.device).read(column))
        "number" -> copy(column = Column.Numbers(column.finiteNumbers()))
        "string" -> asText(TimeFormat(conversion.dateFormat, zone), conversion.joinWith)
        "boolean" -> copy(column = Column.Booleans(column.cells().map(CellValue::isTrueInScript)))
        "enum" -> copy(column = column.withOnly(conversion.enumConfig.text))
        "other" -> copy(column = Column.Texts(column.cells().map { cell -> cell.plainText()?.let(::valueOfJson) }))
        else -> this
    }
}

private fun Column.finiteNumbers(): List<Double?> =
    when (this) {
        is Column.Texts -> {
            values.map { text ->
                text?.replace(oldValue = ",", newValue = "")?.ifEmpty { null }?.let(::scriptNumber)
            }
        }

        is Column.Numbers, is Column.Times, is Column.Booleans, is Column.Nested -> {
            numericCells()
        }
    }.map { number -> number?.takeIf(Double::isFinite) }

private fun CellValue.isTrueInScript(): Boolean =
    when (this) {
        is CellValue.Number -> value != 0.0 && !value.isNaN()
        is CellValue.Time -> epochMilliseconds != 0L
        is CellValue.Text -> value.isNotEmpty()
        is CellValue.Flag -> isTrue
        is CellValue.Several, is CellValue.Nested -> true
        CellValue.Missing -> false
    }

// Grafana stores the place of the text in its list and shows the text.
private fun Column.withOnly(texts: List<String?>): Column =
    if (texts.isEmpty()) this else Column.Texts(cells().map { cell -> cell.plainText().takeIf { it in texts } })
