package org.dr460nf1r3.dragoneye.core.dashboard.execution

import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.Transformation
import org.dr460nf1r3.dragoneye.core.model.StackError.SharedResultMissing.Reason

/** The [panel] and each panel whose result is a part of its result. */
internal fun ResolvedDashboard.sourcesOf(panel: Panel): List<Panel> = usesOf(panel).map { it.panel }.distinct()

/** True if the [panel] or a source of it needs a variable that still loads. */
internal fun ResolvedDashboard.isWaiting(panel: Panel): Boolean =
    waiting.isNotEmpty() && sourcesOf(panel).any { it.key in waiting }

/** All transformations between the data sources and the [panel]. */
internal fun ResolvedDashboard.transformationsFor(panel: Panel): List<Transformation> =
    usesOf(panel).filter { it.hasTransformations }.flatMap { it.panel.transformations }

/** Why the [panel] cannot get the results of its sources, or null if it can. */
internal fun ResolvedDashboard.sharingProblemOf(panel: Panel): Reason? {
    val count = SourceCount(this)
    val sources = count.sourcesOf(panel)
    return when {
        count.hasCircle -> Reason.CIRCLE
        sources > MOST_SOURCES -> Reason.TOO_MANY
        else -> null
    }
}

private data class Use(
    val panel: Panel,
    val hasTransformations: Boolean,
)

// Each panel is there at most two times, however many ways lead to it.
private fun ResolvedDashboard.usesOf(panel: Panel): Collection<Use> {
    val found = linkedSetOf(Use(panel, hasTransformations = true))
    val open = ArrayDeque(found)
    while (open.isNotEmpty()) {
        val next = open.removeFirst().panel
        for (shared in next.targets.mapNotNull { it.shared }) {
            val use = panelWith(shared.id)?.let { Use(it, shared.hasTransformations) }
            if (use != null && found.add(use)) open += use
        }
    }
    return found
}
