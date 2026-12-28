package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardListContent.Folder

private const val FOLDER_UID = "folderUID"
private const val FOLDER_ID = "folderId"

/**
 * The options of a dashboard list. A dashboard from Grafana 6 has some of them in the [panel] itself.
 *
 * Ported from public/app/plugins/panel/dashlist/migrations.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun dashboardListOf(panel: JsonObject): DashboardListContent {
    val options = panel.group("options")
    val standard = DashboardListContent()

    fun flag(
        name: String,
        oldName: String,
        default: Boolean,
    ) = options.flag(name) ?: panel.flag(oldName) ?: default

    return DashboardListContent(
        hasStarred = flag("showStarred", oldName = "starred", default = standard.hasStarred),
        hasRecent = flag("showRecentlyViewed", oldName = "recent", default = standard.hasRecent),
        hasSearch = flag("showSearch", oldName = "search", default = standard.hasSearch),
        hasHeadings = flag("showHeadings", oldName = "headings", default = standard.hasHeadings),
        hasFolders = options.flag("showFolderNames") ?: standard.hasFolders,
        limit = options.count("maxItems") ?: panel.count("limit") ?: standard.limit,
        query = options.text("query") ?: panel.text("query").orEmpty(),
        tags = options.texts("tags").ifEmpty { panel.texts("tags") },
        folder = folderOf(options, panel),
        hasTime = options.flag("keepTime") == true,
        hasVariables = options.flag("includeVars") == true,
    )
}

// The folder with the number 0 stands for the dashboards that are in none.
private fun folderOf(
    options: JsonObject,
    panel: JsonObject,
): Folder {
    val uid = options.text(FOLDER_UID)
    val id = listOf(options, panel).mapNotNull { it[FOLDER_ID] }.firstOrNull { it != JsonNull }
    return when {
        uid != null -> if (uid.isEmpty() || uid == "general") Folder.Root else Folder.One(uid)
        id == null -> Folder.Any
        listOf(options, panel).firstNotNullOfOrNull { it.whole(FOLDER_ID) } == 0 -> Folder.Root
        else -> Folder.Outdated
    }
}
