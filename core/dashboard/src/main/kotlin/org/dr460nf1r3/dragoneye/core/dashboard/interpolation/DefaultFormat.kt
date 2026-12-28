package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

/** How a value becomes a part of a text if its reference names no [ValueFormat]. */
internal fun interface DefaultFormat {
    fun format(value: ReferencedValue): String
}
