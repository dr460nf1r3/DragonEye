package org.dr460nf1r3.dragoneye.core.dashboard.events

import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationQuery
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent

/**
 * The annotations of one panel. Only a query for the annotations of the dashboard looks at the panel of an annotation,
 * because the panel IDs of another dashboard have no meaning here. An annotation that two queries find is there one
 * time, which Grafana only does within one query. Without an ID, it is the same if all but its color is equal.
 *
 * Ported from `filterAnnotations.ts` and `utils.ts` in `packages/scenes/src/querying/layers/annotations` of Grafana
 * Scenes 9.3.0 (Apache-2.0).
 */
internal fun List<AnnotationAnswer>.forPanel(panelId: Long?): List<ChartEvent.Annotation> {
    val known = mutableSetOf<Any>()
    val shown =
        flatMap { answer ->
            val isOwn = answer.query.source is AnnotationQuery.Source.ThisDashboard
            val annotations = answer.annotations.takeIf { answer.query.panels?.includes(panelId) ?: true }.orEmpty()
            annotations
                .filter { !isOwn || it.panelId == null || it.panelId == panelId }
                .filterNot { it.identity in known }
                .also { new -> known.addAll(new.map { it.identity }) }
        }
    val (stored, calculated) = shown.partition { it.id != null }
    return stored.distinctBy { it.id } + calculated
}

private val ChartEvent.Annotation.identity: Any get() = id ?: copy(color = "")

internal fun AnnotationQuery.PanelChoice.includes(panelId: Long?) = panelId in ids != isExcluding
