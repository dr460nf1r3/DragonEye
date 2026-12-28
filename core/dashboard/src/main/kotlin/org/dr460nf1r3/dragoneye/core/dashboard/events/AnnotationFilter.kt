package org.dr460nf1r3.dragoneye.core.dashboard.events

import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationQuery
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent

/**
 * The annotations of one panel. Only a query for the annotations of the dashboard looks at the panel of an annotation,
 * because the panel IDs of another dashboard have no meaning here. An annotation that two queries find is there one
 * time, which Grafana only does within one query.
 *
 * Ported from `filterAnnotations.ts` and `utils.ts` in `packages/scenes/src/querying/layers/annotations` of Grafana
 * Scenes 9.3.0 (Apache-2.0).
 */
internal fun List<AnnotationAnswer>.forPanel(panelId: Long?): List<ChartEvent.Annotation> {
    val shown =
        flatMap { answer ->
            val isOwn = answer.query.source is AnnotationQuery.Source.ThisDashboard
            val annotations = answer.annotations.takeIf { answer.query.panels?.includes(panelId) ?: true }.orEmpty()
            annotations.filter { !isOwn || it.panelId == null || it.panelId == panelId }
        }
    val (stored, calculated) = shown.partition { it.id != null }
    return stored.distinctBy { it.id } + calculated
}

private fun AnnotationQuery.PanelChoice.includes(panelId: Long?) = panelId in ids != isExcluding
