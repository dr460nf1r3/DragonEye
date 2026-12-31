package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.model.InstantSerializer
import java.time.Instant

/** What the user writes. */
@Serializable
public data class AnnotationDraft(
    val text: String,
    val tags: List<String>,
    @Serializable(InstantSerializer::class)
    val start: Instant,
    /** Null for a point in time. */
    @Serializable(InstantSerializer::class)
    val end: Instant? = null,
)
