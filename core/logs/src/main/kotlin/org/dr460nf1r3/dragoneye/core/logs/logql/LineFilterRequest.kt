package org.dr460nf1r3.dragoneye.core.logs.logql

/** The user wants only the lines with this value of a label, or the lines without it. */
public data class LineFilterRequest(
    val label: String,
    val value: String,
    val place: FilterPlace,
    val isWanted: Boolean,
)

/** The [query] with this filter. Null if the query has no place for it. */
public fun LineFilterRequest.appliedTo(query: String): String? {
    val apply = if (isWanted) ::filterFor else ::filterOut
    return apply(query, label, value, place)
}
