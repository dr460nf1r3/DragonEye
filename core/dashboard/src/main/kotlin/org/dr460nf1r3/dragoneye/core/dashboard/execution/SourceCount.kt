package org.dr460nf1r3.dragoneye.core.dashboard.execution

import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard

// Each source adds its frames to the result, so a few panels that show each other twice would give billions of them.
internal const val MOST_SOURCES = 100

/** Counts a source as often as its result is a part of the result, but only up to the limit. */
internal class SourceCount(
    private val dashboard: ResolvedDashboard,
) {
    private val known = mutableMapOf<PanelKey, Int>()
    private val open = mutableSetOf<PanelKey>()
    var hasCircle = false
        private set

    fun sourcesOf(panel: Panel): Int =
        when {
            panel.key in known -> known.getValue(panel.key)
            open.size > MOST_SOURCES -> MOST_SOURCES + 1
            open.add(panel.key) -> countedFor(panel)
            else -> 0.also { hasCircle = true }
        }

    private fun countedFor(panel: Panel): Int {
        val sources = panel.targets.mapNotNull { it.shared }.mapNotNull { dashboard.panelWith(it.id) }
        val count = sources.fold(0) { sum, source -> (sum + 1 + sourcesOf(source)).coerceAtMost(MOST_SOURCES + 1) }
        open -= panel.key
        known[panel.key] = count
        return count
    }
}
