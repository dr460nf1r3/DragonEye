package org.dr460nf1r3.dragoneye.core.transform.feature

/** On which side of its value a cell is. */
public enum class HeatmapCellLayout {
    /** The label of the buckets decides it. */
    AUTO,

    /** The value is the upper limit. */
    LE,

    /** The value is the lower limit. */
    GE,

    /** The value is in the middle. */
    UNKNOWN,
}
