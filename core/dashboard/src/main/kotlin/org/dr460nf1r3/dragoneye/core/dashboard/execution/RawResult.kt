package org.dr460nf1r3.dragoneye.core.dashboard.execution

import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData

/** A transformation can take away what shows that a result has log lines, so the queries and their answers decide. */
internal data class RawResult(
    val data: PanelData,
    val hasLogLines: Boolean,
)
