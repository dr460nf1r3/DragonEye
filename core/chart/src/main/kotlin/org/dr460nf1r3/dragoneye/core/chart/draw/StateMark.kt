package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Offset
import org.dr460nf1r3.dragoneye.core.ui.status.Severity

/** The place of the shape that says the state of a mark without its colour. */
internal data class StateMark(
    val severity: Severity,
    val center: Offset,
    val diameter: Float,
)
