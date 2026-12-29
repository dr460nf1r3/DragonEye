package org.dr460nf1r3.dragoneye.core.dashboard.execution

import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData

/** A transformation can hide that a result has log lines or spans, so the queries and their answers decide. */
internal data class RawResult(
    val data: PanelData,
    val isConfidential: Boolean,
    /** The names of the queries that ran without the filters. */
    val unfiltered: List<String> = emptyList(),
)
