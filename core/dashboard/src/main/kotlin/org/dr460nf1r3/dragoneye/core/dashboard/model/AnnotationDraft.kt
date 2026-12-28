package org.dr460nf1r3.dragoneye.core.dashboard.model

import java.time.Instant

/** What the user writes. */
public data class AnnotationDraft(
    val text: String,
    val tags: List<String>,
    val start: Instant,
    /** Null for a point in time. */
    val end: Instant?,
)
