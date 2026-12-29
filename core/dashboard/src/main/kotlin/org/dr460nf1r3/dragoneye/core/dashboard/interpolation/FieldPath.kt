package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

/** The part of a value that a reference names, as in `${job.zone}`, `${job.0}` or `${filters["env"].operator}`. */
internal data class FieldPath(
    val parts: List<String>,
    /** True if the path starts with a bracket. A dot does not name the label of a filter. */
    val hasBracket: Boolean,
) {
    val text: String get() = parts.joinToString(".")
}
