package org.dr460nf1r3.dragoneye.core.dashboard.variables

import org.dr460nf1r3.dragoneye.core.dashboard.regex.EMPTY
import org.dr460nf1r3.dragoneye.core.dashboard.regex.PatternProblem
import org.dr460nf1r3.dragoneye.core.dashboard.regex.PatternProgram
import org.dr460nf1r3.dragoneye.core.dashboard.regex.PatternSearch
import org.dr460nf1r3.dragoneye.core.dashboard.regex.SlowRegexException
import org.dr460nf1r3.dragoneye.core.dashboard.regex.StepLimit
import org.dr460nf1r3.dragoneye.core.dashboard.regex.endSlotOf
import org.dr460nf1r3.dragoneye.core.dashboard.regex.flagsOf
import org.dr460nf1r3.dragoneye.core.dashboard.regex.programOf
import org.dr460nf1r3.dragoneye.core.dashboard.regex.startSlotOf

private const val SLASH = "/"
private val SLASHED = Regex("""/(.*?)/(g?i?m?y?s?)""")

// The same empty place would come again.
private val IntRange.next: Int get() = last + if (isEmpty()) 2 else 1

/**
 * A regular expression of a dashboard, which finds the same as in JavaScript. All its searches have one limit, so an
 * object is for one calculation and one thread.
 */
public class DashboardRegex private constructor(
    private val program: PatternProgram,
) {
    private val limit = StepLimit(program.expression)

    /** Whether a replacement changes each place and not only the first one. */
    public val isGlobal: Boolean get() = program.flags.isGlobal

    /** Throws [SlowRegexException] if the searches need too many steps. */
    public fun finds(text: String): Boolean = searchIn(text).next(from = 0) != null

    /** Throws [SlowRegexException] if the searches need too many steps. */
    public fun findAll(text: String): Sequence<RegexMatch> {
        val search = searchIn(text)
        return generateSequence(matchAfter(search, text, from = 0)) { last ->
            matchAfter(search, text, last.range.next)
        }
    }

    private fun searchIn(text: String): PatternSearch {
        limit.allow(text)
        return PatternSearch(program, text, limit)
    }

    private fun matchAfter(
        search: PatternSearch,
        text: String,
        from: Int,
    ): RegexMatch? {
        val slots = if (from <= text.length) search.next(from) else null
        return slots?.let { found ->
            val groups =
                (0..program.groups.count).map { group ->
                    val start = found[startSlotOf(group)]
                    if (start == EMPTY) null else text.substring(start..<found[endSlotOf(group)])
                }
            RegexMatch(
                range = found[startSlotOf(0)]..<found[endSlotOf(0)],
                groups = groups,
                named = program.groups.names.mapValues { (_, number) -> groups[number] },
            )
        }
    }

    public companion object {
        /**
         * Null if [text] is not a regular expression. Without slashes it must match the whole value.
         *
         * Ported from packages/grafana-data/src/text/string.ts of Grafana 13.4.0 (Apache-2.0).
         */
        public fun parse(text: String): DashboardRegex? {
            val slashed = SLASHED.matchEntire(text)?.run { destructured.toList() }
            val (pattern, flags) = slashed ?: listOf("^$text$", "")
            return if (slashed == null && text.startsWith(SLASH)) null else compile(text, pattern, flags)
        }

        private fun compile(
            text: String,
            pattern: String,
            flags: String,
        ): DashboardRegex? =
            try {
                DashboardRegex(programOf(text, pattern, flagsOf(flags)))
            } catch (_: PatternProblem) {
                null
            }
    }
}
