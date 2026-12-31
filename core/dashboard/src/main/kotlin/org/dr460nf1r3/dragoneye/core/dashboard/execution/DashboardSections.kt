package org.dr460nf1r3.dragoneye.core.dashboard.execution

import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardItems.Kind
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardListContent.Folder
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary
import java.text.Collator

/**
 * The sections of a dashboard list, in the order of Grafana. The search of Grafana gave [all] dashboards and the
 * [found] ones, both in the order of their titles. The [recent] ones have the newest first.
 *
 * Ported from public/app/plugins/panel/dashlist/DashList.tsx of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun dashboardItemsOf(
    content: DashboardListContent,
    all: List<DashboardSummary>,
    found: List<DashboardSummary>,
    recent: List<DashboardSummary>,
    start: DashboardStart,
): DashboardItems {
    val starred = all.filter { it.isStarred }.take(content.limit)
    val chosen =
        found
            .asSequence()
            .filter { it.isIn(content.folder) && it.tags.containsAll(content.tags) }
            .take(content.limit)
            .sortedWith(compareBy(Collator.getInstance()) { it.title })
            .toList()
    return DashboardItems(
        sections =
            listOfNotNull(
                DashboardItems.Section(Kind.STARRED, starred.entries(content)).takeIf { content.hasStarred },
                DashboardItems.Section(Kind.RECENT, recent.take(content.limit).entries(content)).takeIf {
                    content.hasRecent
                },
                foundSection(content, chosen).takeIf { content.hasSearch },
            ),
        start = start,
    )
}

private fun foundSection(
    content: DashboardListContent,
    chosen: List<DashboardSummary>,
) = DashboardItems.Section(
    kind = Kind.FOUND,
    dashboards = chosen.entries(content).takeIf { content.folder != Folder.Outdated },
)

private fun DashboardSummary.isIn(folder: Folder): Boolean =
    when (folder) {
        Folder.Any, Folder.Outdated -> true
        Folder.Root -> folderUid.isNullOrEmpty()
        is Folder.One -> folderUid == folder.uid
    }

private fun List<DashboardSummary>.entries(content: DashboardListContent): List<DashboardItems.Entry> =
    map { DashboardItems.Entry(uid = it.uid, title = it.title, folder = it.folder.takeIf { content.hasFolders }) }
