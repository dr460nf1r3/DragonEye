package org.dr460nf1r3.dragoneye.feature.dashboards.list

import org.dr460nf1r3.dragoneye.core.ui.state.DataTime
import org.dr460nf1r3.dragoneye.feature.dashboards.NOW
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardOrigin
import org.dr460nf1r3.dragoneye.feature.dashboards.summary
import java.time.Duration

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

/** Four dashboards were open in the last days. */
internal val WITH_RECENT =
    LIST_CONTENT.copy(
        recent =
            listOf(
                "MySQL" to Duration.ofMinutes(5),
                "Blackbox exporter for all external services" to Duration.ofDays(1),
                "Home" to Duration.ofDays(3),
                "Postfix" to Duration.ofDays(4),
            ).map { (title, age) -> RecentItem(summary(uid = title, title = title), NOW - age) },
    )

/** Only the tap on a dashboard does something. */
internal fun listActions(onOpen: (uid: String, origin: DashboardOrigin) -> Unit = { _, _ -> }) =
    DashboardListActions(
        onOpen = onOpen,
        onStar = { _, _ -> },
        onRefresh = {},
        onSignIn = {},
        onOpenSettings = {},
        onClearRecent = {},
    )
