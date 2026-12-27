package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** How a table shows one column. See [FieldOptions] for null. */
@Serializable
public data class CellStyle(
    val isHidden: Boolean? = null,
    val coloring: Coloring? = null,
) {
    public enum class Coloring { NONE, TEXT, BACKGROUND }
}
