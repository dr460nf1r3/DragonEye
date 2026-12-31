package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Table.Sort

/**
 * What the user wants to see of a table. A null [sort] keeps the order of the panel. A row matches if it has each word
 * of the [search] and, for each column in [filters], one of these texts.
 */
internal data class TableChoices(
    val sort: Sort? = null,
    val search: String = "",
    val filters: Map<String, Set<String>> = emptyMap(),
)
