package org.dr460nf1r3.dragoneye.feature.dashboards.dashboard

import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.Row
import org.dr460nf1r3.dragoneye.core.dashboard.model.SectionKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.variablesOf
import org.dr460nf1r3.dragoneye.core.variableview.forUser
import org.dr460nf1r3.dragoneye.feature.dashboards.open.DashboardChoices

/** The rows of a dashboard as a tree, because a closed row or tab hides the ones inside. */
internal class RowTree(
    private val resolved: ResolvedDashboard,
    private val choices: DashboardChoices,
    /** The panels that a condition hides because of their data. */
    private val hidden: Set<PanelKey>,
) {
    // The snapshot of an older version has rows without a key.
    private val inside =
        resolved.rows
            .mapIndexed { index, row -> KeyedRow(row.key.value.ifEmpty { "$index" }, row) }
            .groupBy { it.row.parent }

    /** The rows that the user sees now, in the order of the screen. */
    fun visibleRows(): List<PanelRow> = rowsIn(parent = null)

    private fun rowsIn(parent: SectionKey?): List<PanelRow> {
        val (tabs, rows) = inside[parent].orEmpty().partition { it.row.isTab }
        val selected = tabs.find { it.key == choices.tabs[parent?.value.orEmpty()] } ?: tabs.firstOrNull()
        return rows.flatMap { withInner(rowOf(it), it.row) } +
            selected
                ?.let { withInner(rowOf(it).copy(title = null, tabs = groupOf(parent, tabs)), it.row) }
                .orEmpty()
    }

    private fun withInner(
        shown: PanelRow,
        row: Row,
    ): List<PanelRow> {
        val isClosed = shown.isCollapsed || row.key.value.isEmpty()
        return listOf(shown) + if (isClosed) emptyList() else rowsIn(row.key)
    }

    private fun rowOf(keyed: KeyedRow): PanelRow {
        val (key, row) = keyed
        val title = row.title.takeUnless { row.isHeaderHidden }
        return PanelRow(
            key = key,
            title = title,
            isCollapsed = title != null && !row.isTab && row.isCollapsed xor (key in choices.toggledRows),
            panels = row.panels.filterNot { it.key in hidden },
            variables = resolved.variablesOf(row).forUser(),
        )
    }

    private fun groupOf(
        parent: SectionKey?,
        tabs: List<KeyedRow>,
    ) = TabGroup(
        parent = parent?.value.orEmpty(),
        tabs = tabs.map { TabGroup.Tab(key = it.key, title = it.row.title.orEmpty()) },
        isInner = parent != null,
    )

    private data class KeyedRow(
        val key: String,
        val row: Row,
    )
}
