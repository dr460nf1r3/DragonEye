package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.Row
import org.dr460nf1r3.dragoneye.core.dashboard.model.SectionKey

/** Reads the rows of the classic form. A row is an item between the panels there, so the order tells what is in it. */
internal class RowReader(
    private val panels: PanelParser,
    private val budget: PanelBudget,
) {
    private val keys = UniqueNames(unnamed = "panel")

    fun rowsOf(items: List<JsonObject>): List<Row> {
        val groups = mutableListOf<Group>()
        for (item in items.inGridOrder()) {
            if (!budget.take()) break
            if (item.text("type") == "row") {
                groups += rowOf(item)
            } else {
                val open = groups.lastOrNull()?.takeIf { !it.row.isCollapsed } ?: untitled().also(groups::add)
                open.panels += panelOf(item)
            }
        }
        return groups.map { it.row.copy(panels = it.panels) }
    }

    private fun rowOf(item: JsonObject): Group {
        val row =
            Row(
                key = SectionKey(keys.next(item.text("id"))),
                title = item.text("title").orEmpty(),
                isCollapsed = item.flag("collapsed") == true,
                repeat = item.filledText("repeat"),
                panels = emptyList(),
            )
        val panels = item.groups(PANELS).inGridOrder().takeWhile { budget.take() }
        return Group(row, panels.mapTo(mutableListOf(), ::panelOf))
    }

    private fun untitled() = Group(Row(title = null, isCollapsed = false, repeat = null, panels = emptyList()))

    private fun panelOf(panel: JsonObject) = panels.parse(panel, PanelKey(keys.next(panel.text("id"))))

    private fun List<JsonObject>.inGridOrder() = sortedWith(compareBy({ it.gridPosition().y }, { it.gridPosition().x }))

    // A list that grows, because a copy of the row for each panel needs memory for all panels before it.
    private data class Group(
        val row: Row,
        val panels: MutableList<Panel> = mutableListOf(),
    )
}
