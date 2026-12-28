package org.dr460nf1r3.dragoneye.core.dashboard.model

/** A panel before its first query. A surface gets no values of a panel that [hasPossibleLogLines] marks. */
public data class ListedPanel(
    val panel: Panel,
    val hasPossibleLogLines: Boolean,
)
