package org.dr460nf1r3.dragoneye.core.transform.standard

/** An operation with both of its sides. */
internal data class BinarySides(
    val left: BinarySide,
    val operator: String,
    val right: BinarySide,
) {
    /** The operation then changes each field of this type. */
    val type: String? get() = left.type
}
