package org.dr460nf1r3.dragoneye.core.transform.standard

import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.regex.PatternSyntaxException

/**
 * Reads the times that have the form of a pattern of Moment.js. The names of the months are the English ones.
 * Ported from packages/grafana-data/src/datetime/luxon_moment_compat/format.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal class MomentParser(
    format: String,
) {
    private val readers = mutableListOf<PartReader>()
    private val regex =
        try {
            Regex(patternOf(format), RegexOption.IGNORE_CASE)
        } catch (_: PatternSyntaxException) {
            null
        }

    /** Null if the [text] has another form or no year, or if the date does not exist. */
    fun parse(
        text: String,
        zone: ZoneId,
    ): ZonedDateTime? =
        regex?.matchEntire(text)?.run {
            val values = groupValues.drop(1).zip(readers)
            values.fold(DateParts()) { parts, (value, reader) -> parts.reader(value) }.timeIn(zone)
        }

    private fun patternOf(format: String): String =
        buildString {
            var end = 0
            PARSED_TOKEN.findAll(format).forEach { match ->
                append(literal(format.substring(end..<match.range.first)))
                append(patternOf(match))
                end = match.range.last + 1
            }
            append(literal(format.substring(end)))
        }

    private fun patternOf(match: MatchResult): String {
        val token = match.value
        val (pattern, reader) =
            PARSED_PARTS[if (token.startsWith(FRACTION)) FRACTION else token]
                ?: return literal(match)
        readers += reader
        return "($pattern)"
    }

    private fun literal(match: MatchResult) = literal(match.groupValues.drop(1).joinToString(""))

    private fun literal(text: String) = if (text.isEmpty()) "" else Regex.escape(text)
}
