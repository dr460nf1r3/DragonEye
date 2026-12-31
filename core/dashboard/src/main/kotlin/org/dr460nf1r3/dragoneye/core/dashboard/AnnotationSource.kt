package org.dr460nf1r3.dragoneye.core.dashboard

import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationListRequest
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationRequest
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile

public interface AnnotationSource {
    /** The annotations of all panels. A query that the app does not support has none. */
    public suspend fun read(
        profile: Profile,
        request: AnnotationRequest,
    ): Outcome<List<ChartEvent.Annotation>>

    /** The annotations that users and programs wrote, the newest first. */
    public suspend fun list(
        profile: Profile,
        request: AnnotationListRequest,
    ): Outcome<List<ChartEvent.Annotation>>
}
