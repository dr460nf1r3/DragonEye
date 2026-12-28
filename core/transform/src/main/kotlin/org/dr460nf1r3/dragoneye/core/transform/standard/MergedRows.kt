package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.transform.checkSize
import org.dr460nf1r3.dragoneye.core.transform.keys

/**
 * Finds the rows that become one row. The columns of a name are below each other, and each row of the result has for
 * each of the [names] the place of its value there, or -1.
 *
 * Upstream compares each row with all rows that have the same [shared] values. Here, an index finds the rows whose
 * values are equal or missing, so the time does not grow with the square of the rows.
 *
 * Ported from packages/grafana-data/src/transformations/transformers/merge.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal class MergedRows(
    private val names: List<String>,
    private val shared: Set<String>,
) {
    private val rows = mutableListOf<IntArray>()
    private val cells = names.map { mutableListOf<Any?>() }

    fun sourcesOf(name: Int): IntArray = IntArray(rows.size) { rows[it][name] }

    fun add(table: Map<String, Field>) {
        val places = names.indices.filter { names[it] in table }
        val starts = places.map { cells[it].size }
        places.forEach { cells[it].addAll(table.getValue(names[it]).column.keys) }
        val index = RowIndex(required = places.map { names[it] in shared })
        rows.forEachIndexed { row, sources ->
            index.add(values = places.map { valueAt(name = it, source = sources[it]) }, added = listOf(row))
        }
        repeat(table.getValue(names[places.first()]).column.size) { row ->
            add(row = row, places = places, starts = starts, index = index)
        }
    }

    private fun valueAt(
        name: Int,
        source: Int,
    ) = cells[name].getOrNull(source)

    private fun add(
        row: Int,
        places: List<Int>,
        starts: List<Int>,
        index: RowIndex,
    ) {
        val values = List(places.size) { cells[places[it]][starts[it] + row] }
        val fitting = index.take(values)
        val partners = if (fitting.isEmpty() && values !in index) listOf(newRow()) else fitting
        partners.forEach { partner ->
            places.forEachIndexed { place, name -> rows[partner][name] = starts[place] + row }
        }
        if (partners.isNotEmpty()) index.add(values = values, added = partners)
    }

    private fun newRow(): Int {
        checkSize(rows = rows.size + 1L, columns = names.size)
        rows += IntArray(names.size) { -1 }
        return rows.lastIndex
    }
}
