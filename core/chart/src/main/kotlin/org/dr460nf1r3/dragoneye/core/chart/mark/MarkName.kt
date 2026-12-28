package org.dr460nf1r3.dragoneye.core.chart.mark

import androidx.compose.runtime.Immutable

/** What a colour of a drawing means. */
@Immutable
public data class MarkName(
    val name: String,
    val color: MarkColor,
)
