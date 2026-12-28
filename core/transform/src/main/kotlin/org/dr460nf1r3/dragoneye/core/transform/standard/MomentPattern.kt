package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.time.momentText
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.IsoFields
import java.util.Locale

private val LOCALE = Locale.ENGLISH
private val ZONE_NAME = DateTimeFormatter.ofPattern("zzz", LOCALE)
private const val DIGITS_OF_DAY = 3
private const val DIGITS_OF_SECOND = 9
private const val DAYS_OF_WEEK = 7
private const val HOURS_OF_DAY = 24
private const val LETTERS_OF_DAY = 2

// The longer token comes first. A token that `momentText` knows is here too, because it can contain a shorter one.
private val TOKEN =
    Regex(
        """\\(.)|\[([^\]]*)\]|LTS|LT|L{1,4}|l{1,4}|DDDD|DDD|DD|Do|D|dddd|ddd|dd|d|kk|k|S{1,9}|YYYY|YY|Q|WW|W|E|zz|z""",
    )

// The order of the parts is that of English, which is the default of Grafana.
private val LOCAL_FORMS =
    mapOf(
        "LTS" to "h:mm:ss A",
        "LT" to "h:mm A",
        "L" to "MM/DD/YYYY",
        "LL" to "MMMM D, YYYY",
        "LLL" to "MMMM D, YYYY h:mm A",
        "LLLL" to "dddd, MMMM D, YYYY h:mm A",
        "l" to "M/D/YYYY",
        "ll" to "MMM D, YYYY",
        "lll" to "MMM D, YYYY h:mm A",
        "llll" to "ddd, MMM D, YYYY h:mm A",
    )

private val PARTS: Map<String, (ZonedDateTime) -> String> =
    mapOf(
        "Q" to { time -> time.get(IsoFields.QUARTER_OF_YEAR).toString() },
        "DDD" to { time -> time.dayOfYear.toString() },
        "DDDD" to { time -> time.dayOfYear.toString().padStart(DIGITS_OF_DAY, '0') },
        "dd" to { time -> time.dayOfWeek.getDisplayName(TextStyle.SHORT, LOCALE).take(LETTERS_OF_DAY) },
        "d" to { time -> (time.dayOfWeek.value % DAYS_OF_WEEK).toString() },
        "k" to { time -> time.hourTo24().toString() },
        "kk" to { time -> time.hourTo24().toString().padStart(2, '0') },
        "W" to { time -> time.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR).toString() },
        "WW" to { time -> time.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR).toString().padStart(2, '0') },
        "E" to { time -> time.dayOfWeek.value.toString() },
        "z" to ZONE_NAME::format,
        "zz" to ZONE_NAME::format,
    )

/**
 * A pattern of Moment.js, with the tokens that the clock of the dashboards does not need.
 * Ported from packages/grafana-data/src/datetime/luxon_moment_compat/format.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal class MomentPattern(
    pattern: String,
) {
    private val parts: List<(ZonedDateTime) -> String> = partsOf(pattern)

    fun textOf(time: ZonedDateTime): String = parts.joinToString("") { it(time) }.let { time.momentText(it, LOCALE) }
}

private fun partsOf(pattern: String): List<(ZonedDateTime) -> String> =
    buildList {
        var end = 0
        TOKEN.findAll(pattern).forEach { match ->
            val before = pattern.substring(end..<match.range.first)
            add { before }
            addAll(partsOf(match))
            end = match.range.last + 1
        }
        val rest = pattern.substring(end)
        add { rest }
    }

private fun partsOf(match: MatchResult): List<(ZonedDateTime) -> String> {
    val token = match.value
    val part = PARTS[token]
    val form = LOCAL_FORMS[token]
    return when {
        form != null -> partsOf(form)
        part != null -> partOf { time -> "[${part(time)}]" }
        token.startsWith('S') -> partOf { time -> "[${time.fraction(token.length)}]" }
        token.startsWith('\\') -> partOf { "[${match.groupValues[1]}]" }
        else -> partOf { token }
    }
}

private fun partOf(text: (ZonedDateTime) -> String) = listOf(text)

private fun ZonedDateTime.hourTo24() = if (hour == 0) HOURS_OF_DAY else hour

private fun ZonedDateTime.fraction(digits: Int) = nano.toString().padStart(DIGITS_OF_SECOND, '0').take(digits)
