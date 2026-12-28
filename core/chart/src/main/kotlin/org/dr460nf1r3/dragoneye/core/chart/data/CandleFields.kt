package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.dashboard.model.CandlestickContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.CandlestickContent.Value
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import java.util.TreeSet

private val USUAL_NAMES =
    mapOf(
        Value.OPEN to setOf("open", "o"),
        Value.HIGH to setOf("high", "h", "max"),
        Value.LOW to setOf("low", "l", "min"),
        Value.CLOSE to setOf("close", "c"),
        Value.VOLUME to setOf("volume", "v"),
    )

private val PRICES = setOf(Value.OPEN, Value.HIGH, Value.LOW, Value.CLOSE)

/** The fields of a candlestick panel in one frame. All of them have the same rows, in the order of time. */
internal data class CandleFields(
    val times: List<Long>,
    val values: Map<Value, PanelField>,
    val hasPrice: Boolean,
    /** What the panel shows, first the [values] and then the additional fields. */
    val shown: List<PanelField>,
)

/**
 * Finds the five values by the names of the dashboard or by the usual ones. Null without a time or without numbers.
 * Ported from prepareCandlestickFields in public/app/plugins/panel/candlestick/fields.ts of Grafana 13.4.0
 * (AGPL-3.0-only).
 */
internal fun candleFieldsOf(
    fields: List<PanelField>,
    content: CandlestickContent,
    names: DerivedNames,
): CandleFields? {
    val columns = fields.filter { it.field.column is Column.Numbers && it.frame.times() != null }.onSameTimes()
    if (columns.isEmpty()) return null
    val found = columns.valuesOf(content.fields, names).filterKeys(content::has)
    val others = columns.filter { field -> found.values.none { it === field } }
    val hasPrice = found.keys.containsAll(PRICES)
    val values = if (hasPrice) found.mapValues { (value, field) -> field.besidePrices(value) } else found
    return CandleFields(
        times =
            columns
                .first()
                .frame
                .times()
                .orEmpty()
                .filterNotNull(),
        values = values,
        hasPrice = hasPrice,
        shown = values.values.toList().withoutRepeats() + if (content.isShowingAllFields) others else emptyList(),
    )
}

// The axis of the volume is short, so it has no space for long labels.
private fun PanelField.besidePrices(value: Value): PanelField =
    if (value == Value.VOLUME) copy(display = display.withOptions(options.copy(unit = "short"))) else this

private fun CandlestickContent.has(value: Value): Boolean =
    when (value) {
        Value.OPEN, Value.CLOSE -> true
        Value.HIGH, Value.LOW -> hasPrice
        Value.VOLUME -> hasVolume
    }

private fun List<PanelField>.valuesOf(
    named: Map<Value, String>,
    names: DerivedNames,
): Map<Value, PanelField> {
    val found = Value.entries.mapNotNull { value -> find(value, named[value])?.let { value to it } }.toMap()
    val first = if (Value.OPEN in found || Value.CLOSE in found) null else first()
    val open = found[Value.OPEN] ?: first
    val close = found[Value.CLOSE] ?: open?.unless(Value.CLOSE in named)?.moved(names.nextOpen, by = 1)
    val start = open ?: close?.unless(Value.OPEN in named)?.moved(names.previousClose, by = -1)
    val derived =
        mapOf(
            Value.OPEN to start,
            Value.HIGH to start?.unless(Value.HIGH in named),
            Value.LOW to start?.unless(Value.LOW in named),
            Value.CLOSE to close,
        )
    return Value.entries.mapNotNull { value -> (found[value] ?: derived[value])?.let { value to it } }.toMap()
}

// The app does not replace a field that the dashboard names.
private fun PanelField.unless(isNamed: Boolean): PanelField? = if (isNamed) null else this

private fun List<PanelField>.find(
    value: Value,
    name: String?,
): PanelField? =
    find { name != null && (it.field.name == name || it.name == name) }
        ?: USUAL_NAMES.getValue(value).let { usual -> find { it.name.lowercase() in usual || it.field.name in usual } }

// The row at the end has none beside it, so it keeps the last value.
private fun PanelField.moved(
    name: String,
    by: Int,
): PanelField {
    val numbers = (field.column as Column.Numbers).values
    val moved = numbers.indices.map { numbers[(it + by).coerceIn(numbers.indices)] }
    return copy(field = field.copy(name = name, column = Column.Numbers(moved)), name = name)
}

// Several frames become one that has each time. A row without a time has no place.
private fun List<PanelField>.onSameTimes(): List<PanelField> {
    val samples = map { it.timedNumbers() }
    val hasSeveral = any { it.frame !== first().frame }
    val all =
        if (hasSeveral) {
            samples.flatMapTo(TreeSet()) { column -> column.map { it.time } }.toList()
        } else {
            samples.firstOrNull().orEmpty().map { it.time }
        }
    val time = Field(name = "", labels = emptyMap(), displayName = null, column = Column.Times(all))
    val frame = Frame(refId = "", name = null, fields = listOf(time))
    return zip(samples) { field, column ->
        val values = if (hasSeveral) column.associate { it.time to it.value } else emptyMap()
        val numbers = if (hasSeveral) all.map(values::get) else column.map { it.value }
        field.copy(frame = frame, field = field.field.copy(column = Column.Numbers(numbers)))
    }
}
