package org.dr460nf1r3.dragoneye.core.chart.panel

/** The [mark] is null for a time without a state, because the mark says the state. */
internal data class CursorValue(
    val text: String,
    val mark: LegendItem?,
)
