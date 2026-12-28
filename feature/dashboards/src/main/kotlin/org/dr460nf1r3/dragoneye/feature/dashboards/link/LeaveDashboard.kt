package org.dr460nf1r3.dragoneye.feature.dashboards.link

import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink

/**
 * Follows a link that leaves the dashboard with this [uid]. [LinkSearch] follows the others, because they do not leave
 * the screen.
 */
internal fun ResolvedLink.Target.leave(
    uid: String,
    onOpenDashboard: (ResolvedLink.Target.OneDashboard) -> Unit,
    onOpenPage: (String) -> Unit,
    onStay: () -> Unit = {},
) {
    when (this) {
        is ResolvedLink.Target.Browser -> onOpenPage(url)

        is ResolvedLink.Target.OneDashboard -> if (this.uid == uid) onStay() else onOpenDashboard(this)

        is ResolvedLink.Target.Dashboards,
        is ResolvedLink.Target.Refused,
        -> Unit
    }
}
