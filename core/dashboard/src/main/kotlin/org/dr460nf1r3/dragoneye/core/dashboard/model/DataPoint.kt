package org.dr460nf1r3.dragoneye.core.dashboard.model

/** The place in a panel that the user tapped. Its links can use the values there. */
public data class DataPoint(
    val frame: Frame,
    /** The number of the column in the [frame]. */
    val column: Int,
    /** Null if the value is calculated from several rows, for example the last one of a gauge. */
    val row: Int?,
    /** The value as the panel shows it. */
    val text: String,
    /** The calculated value. The app only reads it without a [row]. */
    val number: Double? = null,
    /** The name that the panel shows for the series. */
    val seriesName: String = "",
    /** The links of the field, after the overrides. */
    val links: List<DataLink> = emptyList(),
)
