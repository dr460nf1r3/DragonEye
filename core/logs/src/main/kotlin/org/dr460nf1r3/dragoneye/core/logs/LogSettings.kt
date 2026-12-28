package org.dr460nf1r3.dragoneye.core.logs

import kotlinx.serialization.Serializable

/** How the user reads logs, for all profiles. */
@Serializable
public data class LogSettings(
    /** False for one line of text for each log line, which scrolls to the side. */
    val isWrapped: Boolean = true,
    /** The number of lines in one page, one of [LogQuery.LIMITS]. */
    val limit: Int = LogQuery.DEFAULT_LIMIT,
)
