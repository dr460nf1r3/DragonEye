package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import java.time.ZoneId
import java.time.ZoneOffset

private const val SECONDS = "X"
private const val MILLISECONDS_OF_SECOND = 1000
private const val FULL_DATE = "YYYY-MM-DD HH:mm:ss"
private const val FULL_DATE_WITH_FRACTION = "YYYY-MM-DD HH:mm:ss.SSS"
private const val RELATIVE = "now"
private val UNIX_FORMATS = setOf("X", "x")
private val DIGITS = Regex("""[0-9]+""")
private val ISO_8601 =
    Regex("""[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2}(?:\.[0-9]{3,})?(?:Z|[-+][0-9]{2}:?[0-9]{2})""")

/**
 * Makes times of the values of a column. The [format] is one of Moment.js, and a text without a zone is in the [zone].
 * A text that is relative to now has no value here, because the data would change with each step of the clock.
 * Ported from packages/grafana-data/src/transformations/transformers/convertFieldType.ts and
 * packages/grafana-data/src/datetime/parser.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal class TimeReader(
    private val format: String?,
    private val zone: ZoneId,
    private val deviceZone: ZoneId,
) {
    private val patterns =
        if (format.isNullOrEmpty()) listOf(FULL_DATE_WITH_FRACTION, FULL_DATE) else listOf(format)
    private val parsers = patterns.map(::MomentParser)
    private val written = MomentPattern(patterns.last())

    fun read(column: Column): Column.Times =
        when (column) {
            is Column.Texts -> Column.Times(texts(column.values))
            is Column.Numbers, is Column.Times -> numbers(column)
            is Column.Booleans, is Column.Nested -> Column.Times(List(column.size) { null })
        }

    private fun numbers(column: Column): Column.Times {
        val numbers = column.numericCells()
        val isNumberFirst = numbers.take(1).any { it != null }
        val isTime = isNumberFirst && (column is Column.Times || format != SECONDS)
        val factor = if (format == SECONDS && !isTime) MILLISECONDS_OF_SECOND else 1
        return Column.Times(
            numbers.map { number ->
                number?.takeIf { it.isFinite() && (isTime || it != 0.0) }?.let { (it * factor).toLong() }
            },
        )
    }

    private fun texts(texts: List<String?>): List<Long?> {
        val isIso = texts.filterNotNull().take(1).any(ISO_8601::matches)
        return texts.map { text ->
            when {
                text.isNullOrEmpty() -> null
                isIso -> looseTimeOf(text, deviceZone)?.toInstant()?.toEpochMilli()
                else -> timeOf(text)
            }
        }
    }

    private fun timeOf(text: String): Long? =
        when {
            RELATIVE in text -> null
            text.endsWith('Z') -> looseTimeOf(text, ZoneOffset.UTC)?.toInstant()?.toEpochMilli()
            format in UNIX_FORMATS -> unixTime(text)
            else -> formattedTime(text) ?: text.takeIf(DIGITS::matches)?.toLongOrNull()
        }

    private fun unixTime(text: String): Long? =
        scriptNumber(text)
            .takeIf { it.isFinite() && text.isNotBlank() }
            ?.let { (it * if (format == SECONDS) MILLISECONDS_OF_SECOND else 1).toLong() }

    // A text in another form also counts, but only with the parts that the format has.
    private fun formattedTime(text: String): Long? {
        val time =
            parsers.firstNotNullOfOrNull { it.parse(text, zone) }
                ?: looseTimeOf(text, zone)
                    ?.withZoneSameInstant(zone)
                    ?.let { parsers.last().parse(written.textOf(it), zone) ?: it }
        return time?.toInstant()?.toEpochMilli()
    }
}
