package org.dr460nf1r3.dragoneye.core.dashboard.execution

import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardItems.Entry
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardItems.Kind
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardListContent.Folder
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary
import org.dr460nf1r3.dragoneye.testing.fakes.cpuTimeOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration.Companion.seconds

class DashboardSectionsTest {
    private val all =
        listOf(
            summary("Älter", tags = listOf("os", "old")),
            summary("alerts", folder = "Main", isStarred = true),
            summary(title = "Disk", folder = "Linux", tags = listOf("os"), isStarred = true),
            summary("Node", folder = "Linux", tags = listOf("os", "old")),
        )

    @Test
    fun `each chosen section is there, in the order of Grafana`() {
        val every = DashboardListContent(hasStarred = true, hasRecent = true, hasSearch = true)

        assertEquals(listOf(Kind.STARRED, Kind.RECENT, Kind.FOUND), sections(every).map { it.kind })
        assertEquals(listOf(Kind.STARRED), sections(DashboardListContent()).map { it.kind })
    }

    @Test
    fun `the recent dashboards keep their order and have the limit of the panel`() {
        val content = DashboardListContent(hasStarred = false, hasRecent = true, limit = 2)

        assertEquals(listOf("Node", "alerts"), sections(content).single().dashboards?.titles())
    }

    @Test
    fun `the limit counts for each section`() {
        val content = DashboardListContent(hasSearch = true, limit = 1)

        assertEquals(listOf(listOf("alerts"), listOf("Älter")), sections(content).map { it.dashboards?.titles() })
    }

    @Test
    fun `the search has a dashboard with all tags in the folder, sorted like words`() {
        assertEquals(listOf("alerts", "Älter", "Disk", "Node"), found(DashboardListContent()))
        assertEquals(listOf("Älter", "Node"), found(DashboardListContent(tags = listOf("old", "os"))))
        assertEquals(listOf("Disk", "Node"), found(DashboardListContent(folder = Folder.One("linux"))))
        assertEquals(listOf("Älter"), found(DashboardListContent(folder = Folder.Root)))
    }

    @Test
    fun `a folder from an old Grafana gives no wrong dashboards`() {
        val content = DashboardListContent(hasStarred = false, hasSearch = true, folder = Folder.Outdated)

        assertEquals(null, sections(content).single().dashboards)
    }

    @Test
    fun `an entry has its folder only if the panel shows it`() {
        val shown = sections(DashboardListContent(limit = 1)).single()
        val hidden = sections(DashboardListContent(limit = 1, hasFolders = false)).single()

        assertEquals(listOf(Entry(uid = "alerts", title = "alerts", folder = "Main")), shown.dashboards)
        assertEquals(listOf(Entry(uid = "alerts", title = "alerts", folder = null)), hidden.dashboards)
    }

    /** The largest answer of the search. */
    @Test
    fun `five thousand dashboards are in their sections within a second`() {
        val many = List(5_000) { summary("Dashboard ${it * 7 % 5_000}", tags = listOf("os"), isStarred = true) }
        val content = DashboardListContent(hasSearch = true, tags = listOf("os"), limit = 5_000)

        val time =
            cpuTimeOf {
                val items =
                    dashboardItemsOf(
                        content = content,
                        all = many,
                        found = many,
                        recent = emptyList(),
                        start = DashboardStart(),
                    )
                assertEquals(10_000, items.sections.sumOf { it.dashboards.orEmpty().size })
            }

        assertTrue("The sections need $time", time < 1.seconds)
    }

    private fun found(content: DashboardListContent) =
        sections(content.copy(hasStarred = false, hasSearch = true)).single().dashboards?.titles()

    private fun List<Entry>.titles() = map { it.title }

    private fun sections(content: DashboardListContent) =
        dashboardItemsOf(
            content = content,
            all = all,
            found = all,
            recent = listOf(all[3], all[1], all[0]),
            start = DashboardStart(),
        ).sections

    private fun summary(
        title: String,
        folder: String? = null,
        tags: List<String> = emptyList(),
        isStarred: Boolean = false,
    ) = DashboardSummary(
        uid = title,
        title = title,
        folder = folder,
        tags = tags,
        isStarred = isStarred,
        folderUid = folder?.lowercase(),
    )
}
