package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.DisplayText
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle.Coloring

internal data class TableColumn(
    val name: String,
    val isNumeric: Boolean,
    val coloring: Coloring,
    val cells: List<DisplayText>,
)
