package org.dr460nf1r3.dragoneye.core.chart.format

import org.dr460nf1r3.dragoneye.core.dashboard.time.momentText
import java.time.Instant
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

internal const val FULL_DATE = "YYYY-MM-DD HH:mm:ss"
internal const val FULL_DATE_MILLISECONDS = "YYYY-MM-DD HH:mm:ss.SSS"
private const val ISO_CLOCK = "HH:mm:ss"
private const val US_DATE = "MM/DD/YYYY h:mm:ss a"
private const val US_CLOCK = "h:mm:ss a"
private const val DATE_PREFIX = "time:"

/**
 * True for a unit whose values are times. Ported from packages/grafana-data/src/field/displayProcessor.ts of Grafana
 * 13.4.0 (Apache-2.0).
 */
internal fun isDateUnit(unit: String): Boolean = unit.startsWith(DATE_PREFIX) || unit.startsWith("dateTime")

/** Ported from packages/grafana-data/src/valueFormats/dateTimeFormatters.ts of Grafana 13.4.0 (Apache-2.0). */
internal fun dateUnit(
    unit: String,
    region: Region,
): UnitFormat =
    UnitFormat { value, _ ->
        if (value.isFinite()) FormattedValue(dateText(unit, value.toLong(), region)) else fixedText(value)
    }

private fun fixedText(value: Double) = FormattedValue(toFixed(value, null))

private fun dateText(
    unit: String,
    epochMilliseconds: Long,
    region: Region,
): String {
    val time = Instant.ofEpochMilli(epochMilliseconds).atZone(region.zone)
    val isToday =
        time.toLocalDate() ==
            region.clock
                .instant()
                .atZone(region.zone)
                .toLocalDate()
    return when (unit) {
        "dateTimeAsIso", "dateTimeAsSystem" -> time.momentText(FULL_DATE, region.locale)
        "dateTimeAsIsoNoDateIfToday" -> time.momentText(if (isToday) ISO_CLOCK else FULL_DATE, region.locale)
        "dateTimeAsUS" -> time.momentText(US_DATE, region.locale)
        "dateTimeAsUSNoDateIfToday" -> time.momentText(if (isToday) US_CLOCK else US_DATE, region.locale)
        "dateTimeAsLocal" -> time.localText(region, hasDate = true)
        "dateTimeAsLocalNoDateIfToday" -> time.localText(region, hasDate = !isToday)
        "dateTimeFromNow" -> relativeText(region.clock.millis() - epochMilliseconds)
        else -> time.momentText(unit.removePrefix(DATE_PREFIX), region.locale)
    }
}

private fun ZonedDateTime.localText(
    region: Region,
    hasDate: Boolean,
): String {
    val clock = DateTimeFormatter.ofLocalizedTime(FormatStyle.MEDIUM)
    val full = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT, FormatStyle.MEDIUM)
    return format((if (hasDate) full else clock).withLocale(region.locale))
}

/** The date and the time as Grafana shows them in a table and at the cursor. */
internal fun dateTimeText(
    epochMilliseconds: Long,
    region: Region,
    hasMilliseconds: Boolean = false,
): String =
    Instant
        .ofEpochMilli(epochMilliseconds)
        .atZone(region.zone)
        .momentText(if (hasMilliseconds) FULL_DATE_MILLISECONDS else FULL_DATE, region.locale)
