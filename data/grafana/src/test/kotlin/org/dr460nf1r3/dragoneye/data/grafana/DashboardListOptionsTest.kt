package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardListContent.Folder
import org.junit.Assert.assertEquals
import org.junit.Test

/** Ported from public/app/plugins/panel/dashlist/migrations.test.ts of Grafana 13.4.0 (AGPL-3.0-only). */
class DashboardListOptionsTest {
    @Test
    fun `reads each option of a dashboard list`() {
        val options =
            """
            "showStarred": false, "showRecentlyViewed": true, "showSearch": true, "showHeadings": false,
            "showFolderNames": false, "maxItems": 3, "query": "Node", "tags": ["os"], "folderUID": "linux",
            "keepTime": true, "includeVars": true
            """.trimIndent()

        val expected =
            DashboardListContent(
                hasStarred = false,
                hasRecent = true,
                hasSearch = true,
                hasHeadings = false,
                hasFolders = false,
                limit = 3,
                query = "Node",
                tags = listOf("os"),
                folder = Folder.One("linux"),
                hasTime = true,
                hasVariables = true,
            )
        assertEquals(expected, parsed(options))
        assertEquals(DashboardListContent(), parsed(""))
    }

    @Test
    fun `a dashboard list from Grafana 6 has its options in the panel`() {
        val panel =
            """
            {"type": "dashlist", "starred": false, "recent": true, "search": true, "headings": false, "limit": 7,
             "query": "hello, query", "tags": ["a"], "folderId": 0}
            """.trimIndent()

        val expected =
            DashboardListContent(
                hasStarred = false,
                hasRecent = true,
                hasSearch = true,
                hasHeadings = false,
                limit = 7,
                query = "hello, query",
                tags = listOf("a"),
                folder = Folder.Root,
            )
        assertEquals(expected, content(panel))
    }

    @Test
    fun `the folder of a dashboard list has a UID or an old number`() {
        assertEquals(Folder.Root, folder(""""folderUID": """""))
        assertEquals(Folder.Root, folder(""""folderUID": "general""""))
        assertEquals(Folder.Any, folder(""""folderUID": null, "folderId": null"""))
        assertEquals(Folder.Outdated, folder(""""folderId": 12"""))
        assertEquals(Folder.One("linux"), folder(""""folderUID": "linux", "folderId": 12"""))
    }

    private fun folder(options: String) = parsed(options).folder

    private fun parsed(options: String) = content("""{"type": "dashlist", "options": {$options}}""")

    private fun content(panel: String) =
        PanelContentParser.parse(Json.parseToJsonElement(panel).jsonObject) as DashboardListContent
}
