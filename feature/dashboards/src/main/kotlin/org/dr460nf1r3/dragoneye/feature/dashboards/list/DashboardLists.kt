package org.dr460nf1r3.dragoneye.feature.dashboards.list

import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary
import org.dr460nf1r3.dragoneye.core.dashboard.model.RecentDashboard
import org.dr460nf1r3.dragoneye.core.ui.choice.haveWordsOf

private const val MOST_RECENT = 4
private val BY_TITLE = compareBy(String.CASE_INSENSITIVE_ORDER, DashboardSummary::title)

/** True if each word of [text] is in the title, the folder or a tag. */
internal fun DashboardSummary.matches(text: String): Boolean = (tags + title + folder.orEmpty()).haveWordsOf(text)

/**
 * The dashboards of this list that are [recent]. One that was deleted, or that the user has no right to, is not in this
 * list, and a starred one is at the top of the screen.
 */
internal fun List<DashboardSummary>.openedLast(recent: List<RecentDashboard>): List<RecentItem> {
    val others = filterNot { it.isStarred }.associateBy { it.uid }
    return recent.mapNotNull { entry -> others[entry.uid]?.let { RecentItem(it, entry.openedAt) } }.take(MOST_RECENT)
}

internal fun List<DashboardSummary>.starredFirst(): List<DashboardSummary> =
    filter { it.isStarred }.sortedWith(BY_TITLE)

/** The folders by name, and before them the dashboards without a folder. A starred dashboard is also in its folder. */
internal fun List<DashboardSummary>.inFolders(): List<DashboardFolder> =
    groupBy { it.folder }
        .map { (name, dashboards) -> DashboardFolder(name, dashboards.sortedWith(BY_TITLE)) }
        .sortedWith(compareBy(nullsFirst(String.CASE_INSENSITIVE_ORDER), DashboardFolder::name))
