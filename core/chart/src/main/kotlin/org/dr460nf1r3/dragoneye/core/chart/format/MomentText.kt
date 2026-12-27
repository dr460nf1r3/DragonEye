package org.dr460nf1r3.dragoneye.core.chart.format

import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

private val MOMENT_TOKEN =
    Regex("""\[([^]]*)]|YYYY|YY|MMMM|MMM|MM|M|DD|Do|D|dddd|ddd|HH|H|hh|h|mm|m|ss|s|SSS|A|a|ZZ|Z|X|x""")

private val JAVA_PATTERNS =
    mapOf(
        "YYYY" to "yyyy",
        "YY" to "yy",
        "DD" to "dd",
        "D" to "d",
        "dddd" to "EEEE",
        "ddd" to "EEE",
        "Z" to "xxx",
        "ZZ" to "xx",
        "A" to "a",
    )

/** Writes a time with a pattern of the library Moment.js, which Grafana uses in its units. */
internal fun ZonedDateTime.momentText(
    pattern: String,
    region: Region,
): String = MOMENT_TOKEN.replace(pattern) { match -> tokenText(match, region) }

private fun ZonedDateTime.tokenText(
    match: MatchResult,
    region: Region,
): String =
    when (val token = match.value) {
        "a" -> javaText("a", region).lowercase(region.locale)
        "Do" -> dayOfMonth.toString() + ordinalSuffix(dayOfMonth.toLong())
        "X" -> toEpochSecond().toString()
        "x" -> toInstant().toEpochMilli().toString()
        else -> if (token.startsWith("[")) match.groupValues.last() else javaText(JAVA_PATTERNS[token] ?: token, region)
    }

private fun ZonedDateTime.javaText(
    pattern: String,
    region: Region,
): String = DateTimeFormatter.ofPattern(pattern, region.locale).format(this)
