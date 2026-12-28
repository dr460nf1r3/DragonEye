package org.dr460nf1r3.dragoneye.core.chart.format

import org.dr460nf1r3.dragoneye.core.chart.data.RefusedExpressions
import org.dr460nf1r3.dragoneye.core.chart.math.Bounds
import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.ValueMapping
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import java.time.ZoneId

internal const val THRESHOLD_COLORS = "thresholds"
private const val CURRENCY = "currency"
private const val LOCALE = "locale"
private const val TEXT_UNIT = "string"

/**
 * Shows the values of one field as the dashboard describes it. The [range] has the lowest and the highest value.
 * Ported from packages/grafana-data/src/field/displayProcessor.ts and packages/grafana-data/src/field/scale.ts of
 * Grafana 13.4.0 (Apache-2.0).
 */
internal class FieldDisplay(
    val options: FieldOptions,
    val range: Bounds,
    private val region: Region,
    private val hasMilliseconds: Boolean = false,
    val refused: RefusedExpressions = RefusedExpressions(),
) {
    private val unit = options.unit.orEmpty()
    private val ramp = options.color?.run { rampStyleOf(mode) }

    /** Whether the colour of a value shows its place between the lowest and the highest one. */
    val isRamp: Boolean get() = ramp != null

    val zone: ZoneId get() = region.zone

    /** Whether two values can have different colours. */
    val hasColors: Boolean =
        isRamp || options.run { color == null || color?.mode == THRESHOLD_COLORS || !mappings.isNullOrEmpty() }

    private val format = unitFormatOf(options.unit, region)

    /** The number of decimals of an axis tick is a hint, which the options of the dashboard overrule. */
    fun show(
        cell: CellValue,
        tickDecimals: Int? = null,
    ): DisplayText {
        val number = numberOf(cell)
        val mapped = mappingOf(cell)
        val color = mapped?.color
        val share = range.shareOf(number)
        return DisplayText(
            value = mapped?.text?.let { FormattedValue(it) } ?: valueOf(cell, number, tickDecimals),
            severity = if (color != null) severityOf(color) else ownSeverity(cell, number, share),
            share = share,
            ramp = ramp.takeIf { color == null && !number.isNaN() },
            number = number,
        )
    }

    /** What the dashboard shows instead of the value. */
    fun mappingOf(cell: CellValue): ValueMapping.Display? = options.mappings.orEmpty().displayOf(cell, refused)

    /** The same options with another unit, for a number that a calculation gives. */
    fun withUnit(unit: String): FieldDisplay = withOptions(options.copy(unit = unit))

    fun withOptions(
        options: FieldOptions,
        range: Bounds = this.range,
    ): FieldDisplay =
        FieldDisplay(
            options = options,
            range = range,
            region = region,
            hasMilliseconds = hasMilliseconds,
            refused = refused,
        )

    private fun numberOf(cell: CellValue): Double =
        when (cell) {
            is CellValue.Number -> cell.value
            is CellValue.Time -> cell.epochMilliseconds.toDouble()
            is CellValue.Flag -> if (cell.isTrue) 1.0 else 0.0
            is CellValue.Text -> if (unit.isEmpty() || unit == TEXT_UNIT) Double.NaN else cell.value.numberOrNaN()
            is CellValue.Several, is CellValue.Nested, CellValue.Missing -> Double.NaN
        }

    private fun valueOf(
        cell: CellValue,
        number: Double,
        tickDecimals: Int?,
    ): FormattedValue =
        when (cell) {
            is CellValue.Number -> if (number.isNaN()) FormattedValue("NaN") else formatted(number, tickDecimals)
            is CellValue.Time -> timeValue(cell)
            is CellValue.Text -> if (number.isNaN()) cell.asText() else format.format(number, options.decimals)
            is CellValue.Flag -> FormattedValue(cell.isTrue.toString())
            is CellValue.Several -> FormattedValue(cell.values.joinToString(", ") { show(it).text })
            is CellValue.Nested, CellValue.Missing -> FormattedValue(options.noValue.orEmpty())
        }

    private fun CellValue.Text.asText() = FormattedValue(value.ifEmpty { options.noValue.orEmpty() })

    private fun timeValue(cell: CellValue.Time): FormattedValue =
        if (isDateUnit(unit)) {
            format.format(cell.epochMilliseconds.toDouble(), options.decimals)
        } else {
            FormattedValue(dateTimeText(cell.epochMilliseconds, region, hasMilliseconds))
        }

    // A tick at 0.06 s is 60 ms, so the decimals that the seconds need are too many.
    private fun formatted(
        number: Double,
        tickDecimals: Int?,
    ): FormattedValue {
        val isFree = options.decimals == null && tickDecimals != null && !hasFixedDecimals()
        val value = format.format(number, if (isFree) tickDecimals else options.decimals)
        val trimmed = value.text.takeIf { isFree }?.toDoubleOrNull()
        return if (trimmed == null) value else value.copy(text = numberText(trimmed))
    }

    private fun hasFixedDecimals(): Boolean =
        isDateUnit(unit) || isBooleanUnit(unit) || unit == LOCALE || unit.startsWith(CURRENCY)

    // Grafana gives a missing value the colour of the first step. That would look as if everything is well.
    private fun ownSeverity(
        cell: CellValue,
        number: Double,
        share: Double,
    ): Severity? {
        val mode = options.color?.mode ?: THRESHOLD_COLORS
        val value = if (number.isNaN()) Double.NEGATIVE_INFINITY else number
        return when {
            cell == CellValue.Missing || cell.isNotANumber() -> null
            mode == THRESHOLD_COLORS -> options.thresholds?.activeStep(value, share)?.let { severityOf(it.color) }
            ramp != null || cell !is CellValue.Flag -> null
            else -> if (cell.isTrue) Severity.OK else Severity.CRITICAL
        }
    }
}

internal fun String.numberOrNaN(): Double = trim().toDoubleOrNull() ?: Double.NaN

internal fun Bounds.shareOf(value: Double): Double =
    ((value - min) / (max - min)).let { share -> if (share.isNaN()) 0.0 else share }
