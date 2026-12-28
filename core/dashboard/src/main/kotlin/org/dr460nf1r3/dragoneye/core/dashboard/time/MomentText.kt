package org.dr460nf1r3.dragoneye.core.dashboard.time

import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val MOMENT_TOKEN =
    Regex("""\[([^\]]*)\]|YYYY|YY|MMMM|MMM|MM|M|DD|Do|D|dddd|ddd|HH|H|hh|h|mm|m|ss|s|SSS|A|a|ZZ|Z|X|x""")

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

/** Writes a time with a pattern of the library Moment.js, which Grafana uses for all its formats. */
public fun ZonedDateTime.momentText(
    pattern: String,
    locale: Locale,
): String = MOMENT_TOKEN.replace(pattern) { match -> tokenText(match, locale) }

private fun ZonedDateTime.tokenText(
    match: MatchResult,
    locale: Locale,
): String =
    when (val token = match.value) {
        "a" -> javaText("a", locale).lowercase(locale)
        "Do" -> dayOfMonth.toString() + ordinalSuffix(dayOfMonth.toLong())
        "X" -> toEpochSecond().toString()
        "x" -> toInstant().toEpochMilli().toString()
        else -> if (token.startsWith("[")) match.groupValues.last() else javaText(JAVA_PATTERNS[token] ?: token, locale)
    }

private fun ZonedDateTime.javaText(
    pattern: String,
    locale: Locale,
): String = DateTimeFormatter.ofPattern(pattern, locale).format(this)
