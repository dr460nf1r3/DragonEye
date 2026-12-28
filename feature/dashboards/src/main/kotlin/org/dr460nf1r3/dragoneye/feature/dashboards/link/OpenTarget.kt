package org.dr460nf1r3.dragoneye.feature.dashboards.link

import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.ui.address.AddressOpener
import org.dr460nf1r3.dragoneye.core.ui.address.ServerAddress

/** Leaves the dashboard [uid] for a link of it. The view model follows the other links, which stay on the screen. */
internal fun ResolvedLink.Target.open(
    uid: String,
    onOpenDashboard: (ResolvedLink.Target.OneDashboard) -> Unit,
    opener: AddressOpener,
) {
    when (this) {
        is ResolvedLink.Target.Browser -> opener.open(ServerAddress(url))
        is ResolvedLink.Target.OneDashboard -> if (this.uid != uid) onOpenDashboard(this)
        is ResolvedLink.Target.Dashboards -> Unit
    }
}

/** Leaves the full screen of a panel of the dashboard [uid]. A link to the same dashboard goes back to it. */
internal fun ResolvedLink.Target.leave(
    uid: String,
    onOpenDashboard: (ResolvedLink.Target.OneDashboard) -> Unit,
    onBack: () -> Unit,
    opener: AddressOpener,
) {
    if (this is ResolvedLink.Target.OneDashboard && this.uid == uid) {
        onBack()
    } else {
        open(uid, onOpenDashboard, opener)
    }
}
