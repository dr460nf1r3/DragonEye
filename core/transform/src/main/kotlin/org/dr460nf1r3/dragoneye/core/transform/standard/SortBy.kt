package org.dr460nf1r3.dragoneye.core.transform.standard

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.dashboard.fields.sourceName
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.rowsAt
import org.dr460nf1r3.dragoneye.core.transform.stepWith

@Serializable
internal data class SortBy(
    val sort: List<Key> = emptyList(),
) {
    @Serializable
    internal data class Key(
        val field: String? = null,
        @SerialName("desc")
        val isDescending: Boolean = false,
        val index: Int? = null,
    )
}

/**
 * An earlier key wins, and a later one only decides between equal rows.
 * Ported from packages/grafana-data/src/transformations/transformers/sortBy.ts and
 * packages/grafana-data/src/dataframe/processDataFrame.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal val SORT_BY = stepWith<SortBy> { frames, _ -> frames.map { it.sortedBy(sort) } }

private fun Frame.sortedBy(keys: List<SortBy.Key>): Frame {
    val found = keys.mapNotNull { key -> columnOf(key)?.to(key.isDescending) }
    val comparable = found.filterNot { (column) -> column is Column.Nested }.ifEmpty { found.take(1) }
    val orders = comparable.map { (column, isDescending) -> column.rowOrder(isDescending) }
    return if (orders.isEmpty()) this else rowsAt(comparable.first().first.sortedRows(orders))
}

private fun Frame.columnOf(key: SortBy.Key): Column? {
    val field =
        if (key.index == null) {
            fields.find { sourceName(it, this, listOf(this)) == key.field }
        } else {
            fields.getOrNull(key.index)
        }
    return field?.column
}
