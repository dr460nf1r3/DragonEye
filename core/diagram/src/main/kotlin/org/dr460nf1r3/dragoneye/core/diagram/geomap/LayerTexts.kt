package org.dr460nf1r3.dragoneye.core.diagram.geomap

import android.content.res.Resources
import org.dr460nf1r3.dragoneye.core.chart.mark.ShownField
import org.dr460nf1r3.dragoneye.core.diagram.R
import org.dr460nf1r3.dragoneye.core.diagram.dimension.numberAt

/** What the panel says about its layers. */
internal class LayerTexts(
    private val words: Resources,
) {
    fun nameOf(
        layer: String,
        index: Int,
    ): String = layer.ifBlank { words.getString(R.string.diagram_layer, index + 1) }

    fun places(count: Int): String = words.getQuantityString(R.plurals.diagram_places, count, count)

    fun noPlaces(name: String): String = words.getString(R.string.diagram_no_places, name)

    fun edge(names: List<String>): String = words.getString(R.string.diagram_edge, names.first(), names.last())

    fun gaps(
        name: String,
        count: Int,
    ): String? = words.getQuantityString(R.plurals.diagram_unknown_places, count, name, count).takeIf { count > 0 }

    /** The number of places, and the lowest and the highest value of the [fields]. */
    fun describe(
        name: String,
        placed: PlacedRows,
        fields: List<ShownField>,
    ): String = (listOf(name, places(placed.rows.size)) + fields.mapNotNull { rangeOf(it, placed) }).joinToString()

    private fun rangeOf(
        field: ShownField,
        placed: PlacedRows,
    ): String? {
        val rows = placed.rows.mapNotNull { (row, _) -> field.numberAt(row)?.let { row to it } }
        if (rows.isEmpty()) return null
        val (low, high) = listOf(rows.minBy { it.second }, rows.maxBy { it.second }).map { field.textAt(it.first) }
        return words.getString(R.string.diagram_range, field.name, low, high)
    }
}
