package org.dr460nf1r3.dragoneye.surface.widget

import org.dr460nf1r3.dragoneye.core.surface.StatValue

/** One value of a panel. The [name] can end with an ellipsis, and [hidden] is how many values have no space. */
internal data class StatLine(
    val value: StatValue,
    val step: WidgetText,
    val name: String?,
    val more: String?,
    val hidden: Int,
)
