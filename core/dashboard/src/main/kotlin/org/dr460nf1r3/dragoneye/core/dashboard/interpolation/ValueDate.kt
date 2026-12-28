package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

import org.dr460nf1r3.dragoneye.core.dashboard.time.momentText
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToLong

private const val DATE_FORMAT = "date"
private const val MILLISECONDS_OF_A_SECOND = 1_000.0
private val NUMBER = Regex("""^[ \t\r\n]*[+-]?[0-9]+""")
private val ISO_WITH_MILLISECONDS = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'").withZone(ZoneOffset.UTC)

/**
 * The [value] by the [format] of a reference, for example `regex`, `join:;` or `date:YYYY-MM`.
 *
 * Ported from `packages/scenes/src/variables/interpolation/formatRegistry.ts` of Grafana Scenes 9.3.0 (Apache-2.0).
 */
internal fun formatted(
    value: ReferencedValue,
    format: String,
    zone: ZoneId,
): String =
    if (format.substringBefore(':') == DATE_FORMAT) {
        value.fixedText ?: dateOf(value, format.substringAfter(':', ""), zone)
    } else {
        ValueFormat.format(name = format, value = value)
    }

// A date in a query must not depend on the language of the phone.
private fun dateOf(
    value: ReferencedValue,
    pattern: String,
    zone: ZoneId,
): String {
    val number =
        value.values
            .singleOrNull()
            ?.let(NUMBER::find)
            ?.run { this.value.trim().toLongOrNull() }
    return when {
        number == null -> "NaN"
        pattern.isEmpty() || pattern == "iso" -> ISO_WITH_MILLISECONDS.format(Instant.ofEpochMilli(number))
        pattern == "ms" -> "$number"
        pattern == "seconds" -> "${(number / MILLISECONDS_OF_A_SECOND).roundToLong()}"
        else -> Instant.ofEpochMilli(number).atZone(zone).momentText(pattern, Locale.ENGLISH)
    }
}
