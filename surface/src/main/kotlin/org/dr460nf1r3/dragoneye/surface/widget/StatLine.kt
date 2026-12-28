package org.dr460nf1r3.dragoneye.surface.widget

import org.dr460nf1r3.dragoneye.core.surface.StatValue

/**
 * One value of a panel. The [name] is behind the value or, if it has no space there, above it. It can end with an
 * ellipsis. [more] says how many values have no space.
 */
internal data class StatLine(
    val value: StatValue,
    val step: WidgetText,
    val name: String?,
    val isNameAbove: Boolean,
    val more: String?,
) {
    val hasNameBehind: Boolean get() = name != null && !isNameAbove
}
