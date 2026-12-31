package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** The log lines of one query as a table. */
@Serializable
public data class LogsTableContent(
    /** The names of the columns in their order. An empty list means the time, the level and the text. */
    val columns: List<String> = emptyList(),
    val table: PanelContent.Table = PanelContent.Table(hasHeader = true, sort = emptyList()),
    /** Only counts if the [table] has no order of its own. */
    val isNewestFirst: Boolean = true,
    /** A touch on a row opens the whole line with its labels. */
    val hasDetails: Boolean = true,
    /** The place of the shown frame in the result. */
    val frame: Int = 0,
) : PanelContent.Listing

/** Whether the panel only shows log lines, which is no question of its result. */
public val PanelContent.isLogs: Boolean get() = this is PanelContent.Logs || this is LogsTableContent
