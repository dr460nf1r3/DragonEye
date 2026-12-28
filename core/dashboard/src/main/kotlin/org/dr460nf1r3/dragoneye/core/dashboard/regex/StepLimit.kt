package org.dr460nf1r3.dragoneye.core.dashboard.regex

// This is about a tenth of a second. A usual pattern needs some steps for each sign of the text.
private const val MAX_STEPS = 10_000_000

// Each way needs memory until it is tried. This is a number of entries in the list of the ways.
private const val MAX_OPEN_WAYS = 1_000_000

/** Counts the steps of a search, because the time of some patterns doubles with each sign of the text. */
internal class StepLimit(
    private val expression: String,
) {
    private var steps = 0L

    fun count(
        more: Int,
        openWays: Int = 0,
    ) {
        steps += more
        if (steps > MAX_STEPS || openWays > MAX_OPEN_WAYS) throw SlowRegexException(expression)
    }
}
