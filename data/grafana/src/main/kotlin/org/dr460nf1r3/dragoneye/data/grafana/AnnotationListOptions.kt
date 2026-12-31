package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.MOST_EVENTS

/** The [options] of an annotations list. Their names are in `panel/annolist/panelcfg.cue` of Grafana. */
internal fun annotationListOf(options: JsonObject): AnnotationListContent {
    val standard = AnnotationListContent()
    return AnnotationListContent(
        limit = options.whole("limit")?.takeIf { it > 0 }?.coerceAtMost(MOST_EVENTS) ?: standard.limit,
        tags = options.texts("tags"),
        isOfDashboard = options.flag("onlyFromThisDashboard") ?: standard.isOfDashboard,
        isInPeriod = options.flag("onlyInTimeRange") ?: standard.isInPeriod,
        hasAuthor = options.flag("showUser") ?: standard.hasAuthor,
        hasTime = options.flag("showTime") ?: standard.hasTime,
        hasTags = options.flag("showTags") ?: standard.hasTags,
        isOpeningPanel = options.flag("navigateToPanel") ?: standard.isOpeningPanel,
        before = options.text("navigateBefore") ?: standard.before,
        after = options.text("navigateAfter") ?: standard.after,
    )
}
