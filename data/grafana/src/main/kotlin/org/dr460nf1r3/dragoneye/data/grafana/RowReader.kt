package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.Row
import org.dr460nf1r3.dragoneye.core.dashboard.model.SectionKey

/** Reads the rows of the classic form. A row is an item between the panels there, so the order tells what is in it. */
internal class RowReader(
    private val panels: PanelParser,
) {
    private val keys = UniqueNames(unnamed = "panel")

    fun rowsOf(items: List<JsonObject>): List<Row> =
        items.inGridOrder().fold(emptyList()) { rows, item ->
            val last = rows.lastOrNull()
            when {
                item.text("type") == "row" -> rows + rowOf(item)
                last == null || last.isCollapsed -> rows + untitledRow(panelOf(item))
                else -> rows.dropLast(1) + last.copy(panels = last.panels + panelOf(item))
            }
        }

    private fun rowOf(row: JsonObject) =
        Row(
            key = SectionKey(keys.next(row.text("id"))),
            title = row.text("title").orEmpty(),
            isCollapsed = row.flag("collapsed") == true,
            repeat = row.filledText("repeat"),
            panels = row.groups(PANELS).inGridOrder().map { panelOf(it) },
        )

    private fun untitledRow(panel: Panel) =
        Row(title = null, isCollapsed = false, repeat = null, panels = listOf(panel))

    private fun panelOf(panel: JsonObject) = panels.parse(panel, PanelKey(keys.next(panel.text("id"))))

    private fun List<JsonObject>.inGridOrder() = sortedWith(compareBy({ it.gridPosition().y }, { it.gridPosition().x }))
}
