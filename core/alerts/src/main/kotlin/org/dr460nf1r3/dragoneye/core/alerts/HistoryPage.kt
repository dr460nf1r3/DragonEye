package org.dr460nf1r3.dragoneye.core.alerts

import kotlinx.serialization.Serializable

/** The newest start is first. */
@Serializable
public data class HistoryPage(
    val occurrences: List<AlertOccurrence>,
    /** Null if there are no more occurrences. */
    val next: Long?,
)
