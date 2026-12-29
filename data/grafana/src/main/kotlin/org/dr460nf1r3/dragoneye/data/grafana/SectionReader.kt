package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.GridPosition
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.RepeatLayout
import org.dr460nf1r3.dragoneye.core.dashboard.model.Row
import org.dr460nf1r3.dragoneye.core.dashboard.model.SectionKey

/** Reads the layout of a dashboard in the v2 form. A row or a tab can have others in it. */
internal class SectionReader(
    private val panels: PanelParser,
    private val variables: VariableParser,
    private val elements: JsonObject,
    private val budget: PanelBudget,
) {
    private val sectionNames = UniqueNames(unnamed = "row")
    private val panelNames = UniqueNames(unnamed = "panel")

    fun rowsOf(layout: JsonObject): List<Row> {
        val top = panelsOf(layout)
        val untitled = Row(title = null, isCollapsed = false, repeat = null, panels = top)
        return listOfNotNull(untitled.takeIf { top.isNotEmpty() }) + sectionsOf(layout, parent = null)
    }

    private fun sectionsOf(
        layout: JsonObject,
        parent: SectionKey?,
    ): List<Row> {
        val spec = layout.group(SPEC)
        val rows = spec.groups("rows").map { it.group(SPEC) to false }
        val tabs = spec.groups("tabs").map { it.group(SPEC) to true }
        return (rows + tabs).asSequence().takeWhile { budget.take() }.flatMapTo(mutableListOf()) { (section, isTab) ->
            val row = sectionOf(section, isTab, parent)
            listOf(row) + sectionsOf(section.group(LAYOUT), row.key)
        }
    }

    // The document has no ID for a section. The title keeps the choices of the user when another section is added.
    private fun sectionOf(
        section: JsonObject,
        isTab: Boolean,
        parent: SectionKey?,
    ): Row {
        val title = section.text("title").orEmpty()
        return Row(
            title = title,
            isCollapsed = section.flag("collapse") == true,
            repeat = section.group(REPEAT).filledText("value"),
            panels = panelsOf(section.group(LAYOUT)),
            key = SectionKey(sectionNames.next(listOfNotNull(parent?.value, title).joinToString("/"))),
            parent = parent,
            isTab = isTab,
            isHeaderHidden = section.flag("hideHeader") == true,
            variables = variables.parseAll(section.groups("variables").map(::classicVariable)),
            conditions = conditionsOf(section, isPanel = false),
        )
    }

    private fun panelsOf(layout: JsonObject): List<Panel> {
        val spec = layout.group(SPEC)
        val items = spec.groups("items").map { it.group(SPEC) }
        return if (layout.text("kind") == "AutoGridLayout") {
            val grid = AutomaticGrid(spec)
            items.mapNotNull { item ->
                val position = grid.next(isRepeated = REPEAT in item)
                panelOf(item, position)?.copy(repeatLayout = RepeatLayout(perRow = grid.columns))
            }
        } else {
            val positions = items.map { it to it.itemPosition() }
            positions.sortedWith(compareBy({ it.second.y }, { it.second.x })).mapNotNull { (item, position) ->
                panelOf(item, position)
            }
        }
    }

    private fun panelOf(
        item: JsonObject,
        position: GridPosition,
    ): Panel? {
        val element = elements[item.group("element").text("name")] as? JsonObject
        if (element == null || !budget.take()) return null
        val key = PanelKey(panelNames.next(element.group(SPEC).text("id")))
        return panels
            .parse(classicPanel(element, item.group(REPEAT)), key)
            .copy(grid = position, conditions = conditionsOf(item, isPanel = true))
    }

    private companion object {
        const val SPEC = "spec"
        const val LAYOUT = "layout"
        const val REPEAT = "repeat"
    }
}
