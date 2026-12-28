package org.dr460nf1r3.dragoneye.feature.dashboards.dashboard

import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.Row
import org.dr460nf1r3.dragoneye.core.dashboard.model.SectionKey
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.open.DashboardChoices
import org.dr460nf1r3.dragoneye.feature.dashboards.panel
import org.dr460nf1r3.dragoneye.feature.dashboards.resolved
import org.dr460nf1r3.dragoneye.feature.dashboards.row
import org.dr460nf1r3.dragoneye.testing.fakes.customVariable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RowTreeTest {
    private val nested =
        listOf(
            row(panel("top")),
            row(title = "Storage", isCollapsed = true),
            row(panel("disk"), title = "Disks").inside("Storage"),
        )
    private val tabs =
        listOf(
            tab(title = "Hosts", panel = "load"),
            tab(title = "Logs", panel = "lines"),
            row(panel("cpu"), title = "CPU").inside("Hosts"),
            row(panel("errors"), title = "Errors").inside("Logs"),
        )

    @Test
    fun `a collapsed row also hides the rows inside`() {
        assertEquals(listOf(null, "Storage"), rowsOf(nested).map { it.title })

        val opened = rowsOf(nested, DashboardChoices(toggledRows = setOf("Storage")))
        assertEquals(listOf(null, "Storage", "Disks"), opened.map { it.title })
    }

    @Test
    fun `only the selected tab has its panels and its rows on the screen`() {
        val first = rowsOf(tabs)
        assertEquals(listOf("load", "cpu"), first.panels())
        assertEquals(
            listOf("Hosts", "Logs"),
            first
                .first()
                .tabs
                ?.run { tabs.map { it.title } },
        )

        val second = rowsOf(tabs, DashboardChoices(tabs = mapOf("" to "Logs")))
        assertEquals(listOf("lines", "errors"), second.panels())
        assertEquals("Logs", second.first().key)
    }

    @Test
    fun `a tab that another value of a variable removes gives its place to the first one`() {
        assertEquals(listOf("load", "cpu"), rowsOf(tabs, DashboardChoices(tabs = mapOf("" to "Gone"))).panels())
    }

    @Test
    fun `a row without a header is always open`() {
        val hidden = row(panel("cpu"), title = "Hidden", isCollapsed = true).copy(isHeaderHidden = true)

        val shown = rowsOf(listOf(hidden)).single()

        assertNull(shown.title)
        assertEquals(false, shown.isCollapsed)
    }

    @Test
    fun `the rows of an old snapshot have no keys, and still open one by one`() {
        val old = nested.map { it.copy(key = SectionKey(""), parent = null, isCollapsed = true) }

        val rows = rowsOf(old, DashboardChoices(toggledRows = setOf("1")))

        assertEquals(3, rows.map { it.key }.distinct().size)
        assertEquals(listOf(false, false, true), rows.map { it.isCollapsed })
    }

    @Test
    fun `a row has its own variables and not the ones around it`() {
        val outer = customVariable("job", listOf("node"))
        val inner = customVariable("host", listOf("web-1"))
        val row = row(panel("cpu"), title = "Hosts").copy(variables = listOf(inner.variable))
        val source =
            resolved(dashboard(row), outer).copy(sections = mapOf(row.key to listOf(inner, outer)))

        assertEquals(listOf(inner), RowTree(source, DashboardChoices(), emptySet()).visibleRows().single().variables)
    }

    @Test
    fun `a panel that its data hides is not in the row`() {
        val source = resolved(dashboard(row(panel("cpu"), panel("errors"))))

        val rows = RowTree(source, DashboardChoices(), hidden = setOf(PanelKey("errors"))).visibleRows()

        assertEquals(listOf("cpu"), rows.panels())
    }

    private fun rowsOf(
        rows: List<Row>,
        choices: DashboardChoices = DashboardChoices(),
    ) = RowTree(resolved(dashboard(*rows.toTypedArray())), choices, hidden = emptySet()).visibleRows()

    private fun List<PanelRow>.panels() = flatMap { row -> row.panels.map { it.key.value } }

    private fun tab(
        title: String,
        panel: String,
    ) = row(panel(panel), title = title).copy(isTab = true)

    private fun Row.inside(parent: String) = copy(parent = SectionKey(parent))
}
