package org.dr460nf1r3.dragoneye.core.surface

/** The shortcuts to dashboards that Android has now. The user puts a [pinned] one on the home screen. */
public data class PublishedShortcuts(
    val dynamic: List<DashboardShortcut> = emptyList(),
    val pinned: List<DashboardShortcut> = emptyList(),
)
