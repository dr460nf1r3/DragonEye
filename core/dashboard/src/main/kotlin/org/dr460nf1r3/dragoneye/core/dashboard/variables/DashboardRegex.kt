package org.dr460nf1r3.dragoneye.core.dashboard.variables

import org.dr460nf1r3.dragoneye.core.dashboard.regex.EMPTY
import org.dr460nf1r3.dragoneye.core.dashboard.regex.PatternProblem
import org.dr460nf1r3.dragoneye.core.dashboard.regex.PatternProgram
import org.dr460nf1r3.dragoneye.core.dashboard.regex.PatternSearch
import org.dr460nf1r3.dragoneye.core.dashboard.regex.SlowRegexException
import org.dr460nf1r3.dragoneye.core.dashboard.regex.StepBudget
import org.dr460nf1r3.dragoneye.core.dashboard.regex.StepLimit
import org.dr460nf1r3.dragoneye.core.dashboard.regex.endSlotOf
import org.dr460nf1r3.dragoneye.core.dashboard.regex.flagsOf
import org.dr460nf1r3.dragoneye.core.dashboard.regex.programOf
import org.dr460nf1r3.dragoneye.core.dashboard.regex.startSlotOf

private const val SLASH = "/"
private val SLASHED = Regex("""/([^\n\r\u2028\u2029]*?)/(g?i?m?y?s?)""")

// Each sign of a pattern needs some objects. A variable with thousands of values can be a part of a pattern.
private const val MAX_LENGTH = 100_000

// The same empty place would come again.
private val IntRange.next: Int get() = last + if (isEmpty()) 2 else 1

/**
 * A regular expression of a dashboard, which finds the same as in JavaScript. [parse] reads it, [finds] and [findAll]
 * search, and [replacedBy] replaces. Every part of the app that has an expression of a dashboard uses these functions.
 * All searches of an object have one limit, so an object is for one calculation and one thread. The expressions of a
 * dashboard itself share one limit for each load.
 *
 * The grammar is that of ECMAScript 2025 without the flags `u` and `v`, with annex B:
 * - `a|b`, `.`, `^`, `$`, `\b`, `\B`
 * - `*`, `+`, `?`, `{2}`, `{2,}` and `{2,3}`, each also lazy with `?`
 * - `(a)`, `(?:a)`, `(?<name>a)`, `\1` and `\k<name>`
 * - `(?=a)`, `(?!a)`, `(?<=a)` and `(?<!a)`
 * - `[a-z]`, `[^a-z]`, `\d`, `\D`, `\w`, `\W`, `\s` and `\S`
 * - `\f`, `\n`, `\r`, `\t`, `\v`, `\cA`, `\x41`, `\u0041` and `\101`. Another sign after a backslash is a text.
 * - the flags `g`, `i`, `m`, `y` and `s` in this order, as in Grafana
 *
 * It does not have two groups with one name and `(?i:a)`, which are new in ECMAScript 2025. A pattern has at most
 * 100,000 signs and 200 levels of groups.
 */
public class DashboardRegex private constructor(
    private val program: PatternProgram,
    private val budget: StepBudget,
    /** False if the owner of the budget decides how much each text adds to it. */
    private val hasOwnBudget: Boolean,
) {
    private val limit = StepLimit(program.expression, budget)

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

    /** The text of a result also needs memory, for example for each place that a replacement repeats the whole text. */
    internal fun count(length: Int) {
        limit.count(length)
    }

    private fun searchIn(text: String): PatternSearch {
        if (hasOwnBudget) budget.allow(text)
        return PatternSearch(program, text, limit)
    }

    private fun matchAfter(
        search: PatternSearch,
        text: String,
        from: Int,
    ): RegexMatch? {
        val slots = if (from <= text.length) search.next(from) else null
        limit.count(program.slots)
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
        public fun parse(text: String): DashboardRegex? = parse(text, sharedBudget = null)

        internal fun parse(
            text: String,
            sharedBudget: StepBudget?,
        ): DashboardRegex? {
            val slashed = SLASHED.matchEntire(text)?.run { destructured.toList() }
            val (pattern, flags) = slashed ?: listOf("^$text$", "")
            val isReadable = text.length <= MAX_LENGTH && (slashed != null || !text.startsWith(SLASH))
            val program = if (isReadable) compile(text, pattern, flags) else null
            return program?.let {
                DashboardRegex(it, sharedBudget ?: StepBudget(), hasOwnBudget = sharedBudget == null)
            }
        }

        private fun compile(
            text: String,
            pattern: String,
            flags: String,
        ): PatternProgram? =
            try {
                programOf(text, pattern, flagsOf(flags))
            } catch (_: PatternProblem) {
                null
            }
    }
}
