package org.dr460nf1r3.dragoneye.surface.widget

/** The first line. The time is next to the [title], or below it if both have no space in one line. */
internal data class ChartHead(
    val title: String? = null,
    val age: String? = null,
    val isAgeBelow: Boolean = false,
)
