package org.dr460nf1r3.dragoneye.core.dashboard.regex

import java.util.concurrent.atomic.AtomicLong

// This is about a tenth of a second.
private const val MAX_STEPS = 10_000_000L

// A usual pattern needs some steps for each sign. With them, a large result does not reach the limit.
private const val STEPS_FOR_SIGN = 50L

/** The steps that all expressions with this budget have together, for example the ones of one load of a dashboard. */
internal class StepBudget {
    private val room = AtomicLong(MAX_STEPS)

    /** Adds the steps for a [text] of a server, which each search needs. */
    fun allow(text: String) {
        val _ = room.addAndGet(STEPS_FOR_SIGN * text.length)
    }

    /** False if there are fewer steps than [steps]. */
    fun take(steps: Int): Boolean = room.addAndGet(-steps.toLong()) >= 0
}
