package org.dr460nf1r3.dragoneye.feature.dashboards.listing

import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardItems.Kind
import org.dr460nf1r3.dragoneye.feature.dashboards.R
import org.junit.Assert.assertEquals
import org.junit.Test

class DashboardRowsTest {
    private val disks = entry("Disks", folder = "Linux")

    @Test
    fun `a heading is there only if the panel has headings`() {
        val items = sections(Kind.STARRED to listOf(disks), Kind.FOUND to listOf(disks))
        val link = DashboardLine.Link(disks)

        assertEquals(
            listOf(DashboardLine.Title(Kind.STARRED), link, DashboardLine.Title(Kind.FOUND), link),
            items.lines(hasHeadings = true).values,
        )
        assertEquals(listOf(link, link), items.lines(hasHeadings = false).values)
    }

    /** The saved data has no recent dashboards. */
    @Test
    fun `a section says why it has no dashboards`() {
        val items = sections(Kind.STARRED to emptyList(), Kind.RECENT to null, Kind.FOUND to null)
        val texts =
            listOf(
                R.string.dashboards_empty,
                R.string.dashboards_panel_not_saved,
                R.string.dashboards_list_old_folder,
            )

        assertEquals(texts.map(DashboardLine::Note), items.lines(hasHeadings = false).values)
    }

    @Test
    fun `empty sections are one empty panel`() {
        val items = sections(Kind.STARRED to emptyList(), Kind.FOUND to emptyList())

        assertEquals(emptyList<DashboardLine>(), items.lines(hasHeadings = true).values)
    }

    private fun sections(vararg sections: Pair<Kind, List<DashboardItems.Entry>?>) =
        DashboardItems(sections.map { (kind, entries) -> DashboardItems.Section(kind, entries) })
}
