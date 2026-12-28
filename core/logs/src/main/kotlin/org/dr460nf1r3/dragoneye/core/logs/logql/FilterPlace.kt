package org.dr460nf1r3.dragoneye.core.logs.logql

/** Where the filter for a label is. */
public enum class FilterPlace {
    /** For the label of a stream. */
    SELECTOR,

    /** For structured metadata and for a label from a parser. A selector cannot find them. */
    PIPELINE,
}
