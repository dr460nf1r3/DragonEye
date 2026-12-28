package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.fields.numbers
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.transform.checkSize
import org.dr460nf1r3.dragoneye.core.transform.keys
import org.dr460nf1r3.dragoneye.core.transform.rowsAt
import org.dr460nf1r3.dragoneye.core.transform.stacked

/**
 * One row for each different key, in the order of the keys. Texts keep the order in which they appear.
 * Ported from packages/grafana-data/src/transformations/transformers/joinDataFrames.ts of Grafana 13.4.0 (Apache-2.0).
 * Ported from src/utils.js of uPlot 1.6.32 (MIT).
 */
internal fun alignedRows(
    keys: List<Column>,
    columns: Int,
): JoinedRows {
    val first = keys.first()
    return if (keys.all { it.keys == first.keys }) {
        checkSize(rows = first.size.toLong(), columns = columns)
        val order = first.ascendingRows()
        JoinedRows(key = first.rowsAt(order), sources = keys.map { order })
    } else {
        val stacked = stacked(keys)
        val places = placesOf(stacked)
        checkSize(rows = places.order.size.toLong(), columns = columns)
        val starts = keys.runningFold(0) { start, key -> start + key.size }
        JoinedRows(
            key = stacked.rowsAt(places.order),
            sources = keys.zip(starts) { key, start -> places.sourcesOf(start, key.size) },
        )
    }
}

private class Places(
    val order: IntArray,
    val placeOf: IntArray,
) {
    fun sourcesOf(
        start: Int,
        size: Int,
    ): IntArray {
        val sources = IntArray(order.size) { -1 }
        repeat(size) { row -> sources[placeOf[start + row]] = row }
        return sources
    }
}

private fun placesOf(stacked: Column): Places {
    val distinct = Distinct.from(stacked.keys)
    val numbers = stacked.numbers()
    val order =
        distinct.firstRows.indices.let { all ->
            if (numbers.isEmpty()) all else all.sortedBy { numbers[distinct.firstRows[it]] ?: 0.0 }
        }
    val places = IntArray(distinct.firstRows.size)
    order.forEachIndexed { place, key -> places[key] = place }
    return Places(
        order = order.map(distinct.firstRows::get).toIntArray(),
        placeOf = IntArray(distinct.places.size) { places[distinct.places[it]] },
    )
}
