package org.dr460nf1r3.dragoneye.core.transform

// Each column takes part in the search for the names of the others, so the time for the names grows with the square.
internal const val MAX_COLUMNS: Int = 5_000

// A join of many series can stay below the limit of the rows and still fill the memory with missing values.
internal const val MAX_CELLS: Long = 5_000_000

/** Stops a step before it builds a result that does not fit into the memory. */
internal fun checkSize(
    rows: Long,
    columns: Int,
) {
    if (rows > MAX_ROWS) throw TooManyRowsProblem()
    val limit =
        when {
            columns > MAX_COLUMNS -> "$MAX_COLUMNS columns"
            rows * columns > MAX_CELLS -> "$MAX_CELLS cells"
            else -> return
        }
    throw TransformationProblem("The result has more than $limit.")
}
