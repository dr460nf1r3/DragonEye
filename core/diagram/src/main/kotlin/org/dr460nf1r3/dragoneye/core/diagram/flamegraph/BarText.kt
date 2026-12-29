package org.dr460nf1r3.dragoneye.core.diagram.flamegraph

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp

/** How the text of a bar looks, and the height of a row that it needs. */
@Immutable
internal data class BarText(
    val style: TextStyle,
    val padding: Dp,
    val rowHeight: Dp,
)
