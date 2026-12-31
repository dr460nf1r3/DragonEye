package org.dr460nf1r3.dragoneye.core.assistant.suggest

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationDraft
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.model.InstantSerializer
import java.time.Instant

@Serializable
public data class AnnotationValues(
    val text: String,
    val tags: List<String>,
    @Serializable(InstantSerializer::class)
    val start: Instant,
    /** Null for a point in time. */
    @Serializable(InstantSerializer::class)
    val end: Instant? = null,
) {
    public fun toDraft(): AnnotationDraft = AnnotationDraft(text = text, tags = tags, start = start, end = end)
}

internal fun ChartEvent.Annotation.values(): AnnotationValues =
    AnnotationValues(text = text, tags = tags, start = start, end = end)
