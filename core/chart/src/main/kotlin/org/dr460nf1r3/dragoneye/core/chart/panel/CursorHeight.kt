package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Where a finger is on the vertical axis, from 0 to 1. Null after a step with the keys, which know only the horizontal
 * axis.
 */
@Stable
internal class CursorHeight {
    var value by mutableStateOf<Float?>(null)
}
