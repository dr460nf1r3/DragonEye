package org.dr460nf1r3.dragoneye.core.chart.panel

/** The category that the user chose, and what a touch on another one does. */
internal data class BarSelection(
    val category: Int?,
    val onChoose: (Int?) -> Unit,
)
