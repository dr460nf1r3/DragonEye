package org.dr460nf1r3.dragoneye.core.dashboard.execution

import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.toWindow
import org.dr460nf1r3.dragoneye.core.dashboard.time.QueryPeriod
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import java.time.Duration
import java.time.Instant

private val LENGTH = Regex("""^[0-9]+[A-Za-z0-9_]""")
private val DEFAULT_LENGTH = Duration.ofMinutes(5)

/**
 * What a touch on each annotation opens. An annotation of no dashboard opens its time on this one.
 *
 * Ported from public/app/plugins/panel/annolist/AnnoListPanel.tsx of Grafana 13.4.0 (AGPL-3.0-only). Grafana starts at
 * the year 1970 for a length with an unknown unit, and the app uses the default length for it.
 */
internal fun List<ChartEvent.Annotation>.toItems(
    content: AnnotationListContent,
    dashboard: ResolvedDashboard,
    period: QueryPeriod,
): AnnotationItems =
    AnnotationItems(
        map { annotation ->
            val own = dashboard.dashboard.uid
            val target =
                annotation.windowIn(content, period)?.let {
                    ResolvedLink.Target.OneDashboard(annotation.dashboardUid ?: own, DashboardStart(it.toWindow()))
                }
            AnnotationItems.Row(
                annotation = annotation,
                target = target,
                panel =
                    annotation.panelId?.takeIf { content.isOpeningPanel && target?.uid == own }?.let { id ->
                        dashboard.rows
                            .flatMap { it.panels }
                            .find { it.id == id }
                            ?.key
                    },
            )
        },
    )

private fun ChartEvent.Annotation.windowIn(
    content: AnnotationListContent,
    period: QueryPeriod,
): TimeRange? {
    fun Instant.moved(
        sign: Char,
        length: String,
    ) = LENGTH.find(length)?.let { period.moved(this, step = "$sign${it.value}") }

    val last = end ?: start
    return TimeRange(
        start = start.moved('-', content.before) ?: start - DEFAULT_LENGTH,
        end = last.moved('+', content.after) ?: last + DEFAULT_LENGTH,
    ).takeIf { start > Instant.EPOCH }
}
