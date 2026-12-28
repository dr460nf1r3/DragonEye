package org.dr460nf1r3.dragoneye.core.dashboard.regex

// This is about a tenth of a second.
private const val MAX_STEPS = 10_000_000L

// A usual pattern needs some steps for each sign. With them, a large result does not reach the limit.
private const val STEPS_FOR_SIGN = 50L

// Each way needs memory until it is tried. This is a number of entries in the list of the ways.
private const val MAX_OPEN_WAYS = 1_000_000

private const val STEPS_BETWEEN_LOOKS = 10_000L

/** Counts the steps of an expression for all its texts, because the time of some patterns doubles with each sign. */
internal class StepLimit(
    private val expression: String,
) {
    private var steps = 0L
    private var limit = MAX_STEPS
    private var nextLook = 0L

    fun allow(text: String) {
        limit += STEPS_FOR_SIGN * text.length
    }

    /** Throws [InterruptedException] if nobody waits for the result any more. */
    fun count(
        more: Int,
        openWays: Int = 0,
    ) {
        steps += more
        if (steps > limit || openWays > MAX_OPEN_WAYS) throw SlowRegexException(expression)
        if (steps >= nextLook) {
            nextLook = steps + STEPS_BETWEEN_LOOKS
            if (Thread.interrupted()) throw InterruptedException()
        }
    }
}
