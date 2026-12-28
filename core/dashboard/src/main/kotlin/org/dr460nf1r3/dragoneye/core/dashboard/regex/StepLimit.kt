package org.dr460nf1r3.dragoneye.core.dashboard.regex

// The numbers that a search keeps in order to go back. They need 16 MB.
private const val MAX_KEPT = 4_000_000

private const val STEPS_BETWEEN_LOOKS = 10_000L

/** Counts the steps of an [expression], because the time of some patterns doubles with each sign. */
internal class StepLimit(
    private val expression: String,
    private val budget: StepBudget,
) {
    private var steps = 0L
    private var nextLook = 0L

    /** Throws [InterruptedException] if nobody waits for the result any more. */
    fun count(
        more: Int,
        kept: Int = 0,
    ) {
        steps += more
        if (!budget.take(more) || kept > MAX_KEPT) throw SlowRegexException(expression)
        if (steps >= nextLook) {
            nextLook = steps + STEPS_BETWEEN_LOOKS
            if (Thread.interrupted()) throw InterruptedException()
        }
    }
}
