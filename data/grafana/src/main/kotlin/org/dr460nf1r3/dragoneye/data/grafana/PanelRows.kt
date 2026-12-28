package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.Row

internal const val PANELS = "panels"

/** Puts the panels of a dashboard into their rows. */
internal class PanelRows(
    private val parser: PanelParser,
) {
    fun parse(panels: List<JsonObject>): List<Row> {
        val keys = UniqueNames(unnamed = "panel")
        return panels.inGridOrder().fold(emptyList()) { rows, item ->
            val last = rows.lastOrNull()
            when {
                item.text("type") == "row" -> rows + rowOf(item, keys)
                last == null || last.isCollapsed -> rows + untitledRow(panelOf(item, keys))
                else -> rows.dropLast(1) + last.copy(panels = last.panels + panelOf(item, keys))
            }
        }
    }

    private fun rowOf(
        row: JsonObject,
        keys: UniqueNames,
    ) = Row(
        title = row.text("title").orEmpty(),
        isCollapsed = row.flag("collapsed") == true,
        repeat = row.filledText("repeat"),
        panels = row.groups(PANELS).inGridOrder().map { panelOf(it, keys) },
    )

    private fun untitledRow(panel: Panel) =
        Row(title = null, isCollapsed = false, repeat = null, panels = listOf(panel))

    private fun panelOf(
        panel: JsonObject,
        keys: UniqueNames,
    ) = parser.parse(panel, PanelKey(keys.next(panel.text("id"))))

    private fun List<JsonObject>.inGridOrder() = sortedWith(compareBy({ it.gridPosition().y }, { it.gridPosition().x }))
}
