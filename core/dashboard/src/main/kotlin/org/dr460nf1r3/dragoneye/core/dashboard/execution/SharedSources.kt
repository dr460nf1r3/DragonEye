package org.dr460nf1r3.dragoneye.core.dashboard.execution

import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.Transformation

/** The [panel] and each panel whose result is a part of its result. */
internal fun ResolvedDashboard.sourcesOf(panel: Panel): List<Panel> = usesOf(panel).map { it.panel }

/** All transformations between the data sources and the [panel]. */
internal fun ResolvedDashboard.transformationsFor(panel: Panel): List<Transformation> =
    usesOf(panel).filter { it.hasTransformations }.flatMap { it.panel.transformations }

private data class Use(
    val panel: Panel,
    val hasTransformations: Boolean,
)

private fun ResolvedDashboard.usesOf(
    panel: Panel,
    hasTransformations: Boolean = true,
    path: List<PanelKey> = emptyList(),
): List<Use> =
    if (panel.key in path) {
        emptyList()
    } else {
        listOf(Use(panel, hasTransformations)) +
            panel.targets.mapNotNull { it.shared }.flatMap { shared ->
                panelWith(shared.id)
                    ?.let { usesOf(it, shared.hasTransformations, path + panel.key) }
                    .orEmpty()
            }
    }
