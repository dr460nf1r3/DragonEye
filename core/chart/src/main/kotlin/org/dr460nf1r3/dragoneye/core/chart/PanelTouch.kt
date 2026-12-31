package org.dr460nf1r3.dragoneye.core.chart

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataPoint
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.logs.LogLine

/** What the caller does after a touch in a panel. */
@Immutable
public data class PanelTouch(
    /** A value that has links. */
    public val onPoint: (DataPoint) -> Unit,
    /** A link in the details of a row. */
    public val onLink: (ResolvedLink) -> Unit,
    /** The lines around a log line. Null if the caller cannot show them. */
    public val onShowSurrounding: ((LogLine) -> Unit)? = null,
    /** Sorts and filters the rows of a table. Without it, the table keeps the order of the panel. */
    public val table: TableControl? = null,
)
