package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.fields.numbers
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.rowsAt

private const val SAMPLES = 50

/**
 * Tests a few samples of the values, so a value at the wrong place can stay unseen in a long column.
 * Ported from packages/grafana-data/src/transformations/transformers/joinDataFrames.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun isLikelyAscending(
    values: List<Double?>,
    samples: Int = SAMPLES,
): Boolean {
    val first = values.indexOfFirst { it != null }
    val last = values.indexOfLast { it != null }
    if (last <= first) return true
    val stride = ((last - first + 1) / samples).coerceAtLeast(1)
    return (first..last step stride)
        .mapNotNull(values::get)
        .zipWithNext()
        .all { (value, next) -> next > value }
}

/** The rows in the order of this column. A column of texts keeps its order. */
internal fun Column.ascendingRows(): IntArray =
    if (isLikelyAscending(numbers())) IntArray(size) { it } else sortedRows(listOf(rowOrder(isDescending = false)))

/**
 * Sorts the rows only if a sample of the key has no order.
 * Ported from packages/grafana-data/src/transformations/transformers/joinDataFrames.ts
 * of Grafana 13.4.0 (Apache-2.0).
 */
internal fun Frame.sortedIfNeeded(key: Column): Frame =
    if (isLikelyAscending(key.numbers())) this else rowsAt(key.ascendingRows())
