package org.dr460nf1r3.dragoneye.core.dashboard.variables

import com.google.re2j.Pattern
import com.google.re2j.PatternSyntaxException

private val GROUP_NAME = Regex("""\(\?<([A-Za-z]\w*)>""")

private val FLAGS =
    mapOf(
        RegexOption.IGNORE_CASE to Pattern.CASE_INSENSITIVE,
        RegexOption.MULTILINE to Pattern.MULTILINE,
        RegexOption.DOT_MATCHES_ALL to Pattern.DOTALL,
    )

/** Finds the places in a text that fit a pattern. */
internal fun interface RegexEngine {
    fun findAll(text: String): Sequence<RegexMatch>

    companion object {
        /**
         * Any editor of a dashboard can write a pattern, so the time must not explode with the length of the text.
         * RE2/J has this property and no look-around and no references to a group. Only a pattern with one of them uses
         * the engine of the platform, which the app cannot stop. Null if no engine understands the [pattern].
         */
        fun compile(
            pattern: String,
            options: Set<RegexOption>,
        ): RegexEngine? = linear(pattern, options) ?: platform(pattern, options)

        private fun linear(
            pattern: String,
            options: Set<RegexOption>,
        ): RegexEngine? =
            try {
                val compiled = Pattern.compile(pattern, options.sumOf(FLAGS::getValue))
                RegexEngine { text -> compiled.placesIn(text) }
            } catch (_: PatternSyntaxException) {
                null
            }

        private fun platform(
            pattern: String,
            options: Set<RegexOption>,
        ): RegexEngine? =
            try {
                val compiled = Regex(pattern, options)
                val names = GROUP_NAME.findAll(pattern).map { it.groupValues.last() }.toSet()
                RegexEngine { text -> compiled.findAll(text).map { it.toPlace(names) } }
            } catch (_: java.util.regex.PatternSyntaxException) {
                null
            }
    }
}

private fun Pattern.placesIn(text: String): Sequence<RegexMatch> {
    val matcher = matcher(text)
    return generateSequence { if (matcher.find()) matcher else null }.map { found ->
        RegexMatch(
            range = found.start()..<found.end(),
            groups = (0..found.groupCount()).map(found::group),
            named = namedGroups().mapValues { (_, index) -> found.group(index) },
        )
    }
}

private fun MatchResult.toPlace(names: Set<String>): RegexMatch =
    RegexMatch(range = range, groups = groups.map { it?.value }, named = names.associateWith { groups[it]?.value })
