package org.dr460nf1r3.dragoneye.feature.dashboards.event

import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationDraft
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.ui.navigation.Prefill
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.AnnotationContent
import java.time.Instant

internal sealed interface AnnotationAction {
    data class Show(
        val events: List<ChartEvent>,
    ) : AnnotationAction

    /** The [end] is null for a point in time. */
    data class Add(
        val start: Instant,
        val end: Instant?,
    ) : AnnotationAction

    data class Edit(
        val annotation: ChartEvent.Annotation,
    ) : AnnotationAction

    /** Opens the form with the content of another screen. */
    data class Fill(
        val prefill: Prefill<AnnotationContent>,
    ) : AnnotationAction

    /** Asks the user before it deletes the [annotation]. Null takes the question back. */
    data class AskDeletion(
        val annotation: ChartEvent.Annotation?,
    ) : AnnotationAction

    data object Delete : AnnotationAction

    data class Save(
        val draft: AnnotationDraft,
    ) : AnnotationAction

    data class Undo(
        val id: Long,
    ) : AnnotationAction

    data object Close : AnnotationAction

    data object ConsumeNotice : AnnotationAction
}
