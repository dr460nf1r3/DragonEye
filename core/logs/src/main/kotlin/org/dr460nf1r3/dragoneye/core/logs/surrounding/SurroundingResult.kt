package org.dr460nf1r3.dragoneye.core.logs.surrounding

import org.dr460nf1r3.dragoneye.core.logs.LogQuery.Direction
import org.dr460nf1r3.dragoneye.core.model.StackError

public data class SurroundingResult(
    /** Null until Loki gave the first ones. */
    val lines: SurroundingLines? = null,
    /** Why there are no [lines]. */
    val problem: StackError? = null,
    /** Loki does not know a label of the line, so there is no way to ask for its stream. */
    val isWithoutStream: Boolean = false,
    val newer: End = End(),
    val older: End = End(),
) {
    /** One end of the list. */
    public data class End(
        val isLoading: Boolean = false,
        /** Why the list does not continue here. */
        val problem: StackError? = null,
    )
}

internal fun SurroundingResult.endOf(direction: Direction): SurroundingResult.End =
    if (direction == Direction.FORWARD) newer else older

internal fun SurroundingResult.with(
    direction: Direction,
    end: SurroundingResult.End,
): SurroundingResult = if (direction == Direction.FORWARD) copy(newer = end) else copy(older = end)
