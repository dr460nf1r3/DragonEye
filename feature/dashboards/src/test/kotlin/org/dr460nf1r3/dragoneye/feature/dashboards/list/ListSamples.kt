package org.dr460nf1r3.dragoneye.feature.dashboards.list

import org.dr460nf1r3.dragoneye.core.ui.state.DataTime
import org.dr460nf1r3.dragoneye.feature.dashboards.NOW
import org.dr460nf1r3.dragoneye.feature.dashboards.summary

private val DASHBOARDS =
    listOf(
        summary(
            uid = "node",
            title = "Node overview",
            folder = "Linux",
            isStarred = true,
            tags = listOf("os", "hardware"),
        ),
        summary(uid = "postgres", title = "PostgreSQL replication and locks", folder = "Databases", isStarred = true),
        summary(uid = "traefik", title = "Traefik", folder = "Network", isStarred = true, tags = listOf("proxy")),
        summary(uid = "mysql", title = "MySQL", folder = "Databases"),
        summary(uid = "home", title = "Home"),
    )

internal val LIST_CONTENT =
    DashboardListState.Content(
        folders = DASHBOARDS.inFolders(),
        starred = DASHBOARDS.starredFirst(),
        problem = null,
        isFiltered = false,
        isRefreshing = false,
        time = DataTime(NOW),
    )

/** Only the tap on a dashboard does something. */
internal fun listActions(onOpen: (uid: String, isRow: Boolean) -> Unit = { _, _ -> }) =
    DashboardListActions(onOpen = onOpen, onStar = { _, _ -> }, onRefresh = {}, onSignIn = {}, onOpenSettings = {})
