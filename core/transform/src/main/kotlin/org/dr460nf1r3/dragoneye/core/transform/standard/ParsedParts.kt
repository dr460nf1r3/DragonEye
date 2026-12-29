package org.dr460nf1r3.dragoneye.core.transform.standard

import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

private const val HOURS_OF_DAY = 24
private const val CENTURY = 1900
private const val YEARS_OF_CENTURY = 100

// A year of two digits up to this one is in this century.
private const val LAST_YEAR = 60

private const val UP_TO_TWO_DIGITS = """[0-9]{1,2}"""

/** Puts what a token found into the parts of a time. */
internal typealias PartReader = DateParts.(String) -> DateParts

/** All tokens with a fraction of a second have several of this letter. */
internal const val FRACTION: String = "S"

/** A token of a pattern, or a text between brackets or behind a backslash. */
internal val PARSED_TOKEN: Regex =
    Regex("""\\(.)|\[([^\]]*)\]|MMMM|MMM|MM?|DDDD|DDD|DD|Do|D|dddd|ddd|dd|d|YYYY|YY|HH?|hh?|kk?|mm?|ss?|S+|ZZ?|A|a""")

private val MONTH_NAMES: Map<String, Int> =
    listOf(TextStyle.FULL, TextStyle.SHORT)
        .flatMap { style -> Month.entries.map { it.getDisplayName(style, Locale.ENGLISH) to it.value } }
        .associate { (name, number) -> name.lowercase(Locale.ROOT) to number }

/** For each token, what it finds and what it means. */
internal val PARSED_PARTS: Map<String, Pair<String, PartReader>> =
    buildMap {
        put("YYYY", """[0-9]{4}""" to { copy(year = it.toInt()) })
        put("YY", """[0-9]{2}""" to { copy(year = fullYear(it.toInt())) })
        put("DDD", """[0-9]{1,3}""" to { copy(dayOfYear = it.toInt()) })
        put("DDDD", """[0-9]{3}""" to { copy(dayOfYear = it.toInt()) })
        put("Do", """[0-9]{1,2}(?:st|nd|rd|th)""" to { copy(day = it.dropLast(2).toInt()) })
        put(FRACTION, """[0-9]{1,9}""" to { copy(nanosecond = nanosecondsOf(it)) })
        putAll("MMMM", "MMM", pattern = MONTH_NAMES.keys.joinToString("|")) {
            copy(month = MONTH_NAMES.getValue(it.lowercase(Locale.ROOT)))
        }
        putAll("dddd", "ddd", "dd", "d", pattern = """[a-z]+|[0-9]""") { this }
        putAll("MM", "M") { copy(month = it.toInt()) }
        putAll("DD", "D") { copy(day = it.toInt()) }
        putAll("HH", "H", "hh", "h") { copy(hour = it.toInt()) }
        putAll("kk", "k") { copy(hour = it.toInt() % HOURS_OF_DAY) }
        putAll("mm", "m") { copy(minute = it.toInt()) }
        putAll("ss", "s") { copy(second = it.toInt()) }
        putAll("ZZ", "Z", pattern = """[-+][0-9]{2}:?[0-9]{2}""") { copy(offset = it) }
        putAll("A", "a", pattern = "am|pm") { copy(isAfternoon = it.startsWith('p', ignoreCase = true)) }
    }

private fun MutableMap<String, Pair<String, PartReader>>.putAll(
    vararg tokens: String,
    pattern: String = UP_TO_TWO_DIGITS,
    reader: PartReader,
) {
    tokens.forEach { put(it, pattern to reader) }
}

private fun fullYear(year: Int) = CENTURY + year + if (year > LAST_YEAR) 0 else YEARS_OF_CENTURY
