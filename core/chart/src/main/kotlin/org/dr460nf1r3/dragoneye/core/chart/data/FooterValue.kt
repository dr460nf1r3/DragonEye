package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation

/** One line below a column. The [label] is null if the first column already has it, and the [text] if there is none. */
internal data class FooterValue(
    val label: Calculation?,
    val text: String?,
)
