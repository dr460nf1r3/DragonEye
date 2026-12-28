package org.dr460nf1r3.dragoneye.core.dashboard.model

import java.time.ZoneId

/** The place in a panel that the user tapped. Its links can use the values there. */
public data class DataPoint(
    /** The value as the panel shows it. */
    val text: String,
    /** The name that the panel shows for the series. */
    val seriesName: String,
    /** The links of the field, after the overrides. */
    val links: List<DataLink>,
    /** For the links that have a date in them. */
    val zone: ZoneId,
    val names: PointNames,
)
