package org.dr460nf1r3.dragoneye.core.dashboard.model

/** The labels, or the values of a label, that a filter can have. */
public data class Suggestions(
    val texts: List<String>,
    /** False if the queries of the dashboard are too long, so the app only asked for a part of them. */
    val isComplete: Boolean = true,
)
