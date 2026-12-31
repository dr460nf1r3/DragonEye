package org.dr460nf1r3.dragoneye.core.assistant.suggest

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey

/** The screen of one panel, which has the form for its annotations. */
@Serializable
public data class PanelPlace(
    val dashboardUid: String,
    val panel: PanelKey,
)

/** Null for a repeated panel, because each of its copies has another key and the same [panelId]. */
internal fun Dashboard.placeOf(panelId: Long): PanelPlace? {
    val row = rows.find { row -> row.panels.any { it.id == panelId } } ?: return null
    val panel = row.panels.first { it.id == panelId }
    val sections = generateSequence(row) { child -> rows.find { it.key == child.parent } }
    val isRepeated = panel.repeat != null || sections.any { it.repeat != null }
    return if (isRepeated) null else PanelPlace(uid, panel.key)
}
