package org.dr460nf1r3.dragoneye.core.query.completion

/** One entry of the list. */
public data class Completion(
    val kind: Kind,
    val label: String,
    /** The text for the query, which can have quotes or braces that the [label] does not have. */
    val insertion: String,
    /** The place of the cursor in the [insertion] after it is in the query. */
    val cursor: Int = insertion.length,
    /** The signature of a function or the type of a metric. */
    val detail: String = "",
    val documentation: String = "",
    /** The query needs more after this one, so ask for the next list at once. */
    val isOpen: Boolean = false,
) {
    public enum class Kind { HISTORY, FUNCTION, METRIC, LABEL_NAME, LABEL_VALUE, DURATION, KEYWORD }
}
