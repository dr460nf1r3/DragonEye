package org.dr460nf1r3.dragoneye.core.dashboard.model

/**
 * A panel before its first query. A surface gets no values of a panel that [isConfidential] marks, because its answer
 * can have a log line or a trace.
 */
public data class ListedPanel(
    val panel: Panel,
    val isConfidential: Boolean,
)
