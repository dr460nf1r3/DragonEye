package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

import java.util.concurrent.atomic.AtomicInteger

/**
 * The most signs that values can add to one query, to the options of all variables of a dashboard, or to all copies of
 * its panels. A variable in a variable can double the length at each step.
 */
internal const val MOST_SIGNS: Int = 1_000_000

/** Counts what the values add to the texts that share it. */
internal class TextBudget(
    most: Int = MOST_SIGNS,
) {
    private val room = AtomicInteger(most)

    /** How many signs a text can have at most. */
    val left: Int get() = room.get().coerceAtLeast(0)

    /** False if there is no room for the [text]. A text without a sign counts too, or it could take forever. */
    fun take(text: String): Boolean = room.updateAndGet { (it - text.length - 1).coerceAtLeast(-1) } >= 0
}
