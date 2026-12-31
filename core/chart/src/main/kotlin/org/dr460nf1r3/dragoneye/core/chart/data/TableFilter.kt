package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Table.Sort
import org.dr460nf1r3.dragoneye.core.ui.choice.haveWordsOf

/** The columns with a filter that the dashboard turned on. The user has to see a column to filter it. */
internal fun List<PanelField>.filterable(): List<PanelField> =
    filter { it.options.cell?.isFilterable == true && !it.isHidden && !it.hasTables }.distinctBy { it.name }

/** The rows with what the user looks for, in the order of the result. As in Grafana, a filter compares shown texts. */
internal fun matchingRows(
    fields: List<PanelField>,
    choices: TableChoices,
): List<Int> {
    val rows = fields.rows().toList()
    val filters = fields.filterable().mapNotNull { field -> choices.filters[field.name]?.let { field to it } }
    val searched = if (choices.search.isBlank()) emptyList() else fields.filter { !it.isHidden && !it.hasTables }
    return if (filters.isEmpty() && searched.isEmpty()) {
        rows
    } else {
        rows.filter { row ->
            filters.all { (field, texts) -> field.textAt(row) in texts } &&
                (searched.isEmpty() || searched.map { it.textAt(row) }.haveWordsOf(choices.search))
        }
    }
}

/** Each text of the column one time, in the order of the values. */
internal fun PanelField.distinctTexts(): List<String> =
    rowOrder(listOf(this), listOf(Sort(name, isDescending = false))).mapTo(linkedSetOf(), ::textAt).toList()

private fun PanelField.textAt(row: Int): String = cellDisplay(row).text
