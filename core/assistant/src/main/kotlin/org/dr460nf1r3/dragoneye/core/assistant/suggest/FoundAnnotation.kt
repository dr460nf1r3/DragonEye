package org.dr460nf1r3.dragoneye.core.assistant.suggest

import org.dr460nf1r3.dragoneye.core.dashboard.AnnotationSource
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationListRequest
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.dashboard.model.MOST_EVENTS
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.then

/** The annotation as it is now. Null if it is none of the newest ones of the [dashboard], or of all without one. */
internal suspend fun AnnotationSource.find(
    profile: Profile,
    id: Long,
    dashboard: String?,
): Outcome<ChartEvent.Annotation?> {
    val request = AnnotationListRequest(limit = MOST_EVENTS, tags = emptyList(), dashboardUid = dashboard, range = null)
    return list(profile, request).then { all -> Outcome.Success(all.find { it.id == id }) }
}
