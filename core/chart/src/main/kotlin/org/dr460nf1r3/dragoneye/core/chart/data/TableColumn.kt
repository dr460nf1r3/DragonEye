package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle.Alignment
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle.Look

/** A column with its rows and with one text for each calculation of its [footer]. */
internal data class TableColumn(
    val name: String,
    val look: Look,
    val alignment: Alignment,
    val width: Int?,
    val minWidth: Int?,
    val isWrapped: Boolean,
    val ranges: List<GaugeRange>,
    val cells: List<TableCell>,
    val footer: List<FooterValue>,
)
