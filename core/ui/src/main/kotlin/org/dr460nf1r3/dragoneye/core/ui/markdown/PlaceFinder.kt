package org.dr460nf1r3.dragoneye.core.ui.markdown

/**
 * Finds the next place that [isOne] accepts. No start is lower than the one before, so it reads the text only one time.
 */
internal class PlaceFinder(
    text: String,
    private val isOne: (Int) -> Boolean,
) {
    /** The answer if there is no such place. */
    val end: Int = text.length
    private var known = -1

    fun next(start: Int): Int {
        if (known < start) {
            known = start
            while (known < end && !isOne(known)) known++
        }
        return known
    }
}
