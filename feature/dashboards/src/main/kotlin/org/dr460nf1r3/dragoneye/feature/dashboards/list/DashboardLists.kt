package org.dr460nf1r3.dragoneye.feature.dashboards.list

import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary

private val BY_TITLE = compareBy(String.CASE_INSENSITIVE_ORDER, DashboardSummary::title)
private val WORD_BORDER = Regex("""[ \t\r\n]+""")

/** True if each word of [text] is in the title, the folder or a tag. */
internal fun DashboardSummary.matches(text: String): Boolean =
    text.trim().split(WORD_BORDER).all { word ->
        (tags + title + folder.orEmpty()).any { it.contains(word, ignoreCase = true) }
    }

internal fun List<DashboardSummary>.starredFirst(): List<DashboardSummary> =
    filter { it.isStarred }.sortedWith(BY_TITLE)

/** The folders by name, and before them the dashboards without a folder. A starred dashboard is also in its folder. */
internal fun List<DashboardSummary>.inFolders(): List<DashboardFolder> =
    groupBy { it.folder }
        .map { (name, dashboards) -> DashboardFolder(name, dashboards.sortedWith(BY_TITLE)) }
        .sortedWith(compareBy(nullsFirst(String.CASE_INSENSITIVE_ORDER), DashboardFolder::name))
