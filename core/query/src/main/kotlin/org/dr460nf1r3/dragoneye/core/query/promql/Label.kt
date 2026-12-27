package org.dr460nf1r3.dragoneye.core.query.promql

/** One matcher of a selector. */
internal data class Label(
    val name: String,
    val value: String,
    val operator: String,
)
