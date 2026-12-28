package org.dr460nf1r3.dragoneye.feature.dashboards.link

import androidx.compose.ui.platform.UriHandler
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink

/** Leaves the dashboard [uid] for a link of it. The view model follows the other links, which stay on the screen. */
internal fun ResolvedLink.Target.open(
    uid: String,
    onOpenDashboard: (ResolvedLink.Target.OneDashboard) -> Unit,
    browser: UriHandler,
) {
    when (this) {
        is ResolvedLink.Target.Browser -> browser.openAddress(url)
        is ResolvedLink.Target.OneDashboard -> if (this.uid != uid) onOpenDashboard(this)
        is ResolvedLink.Target.Dashboards -> Unit
    }
}

/** Leaves the full screen of a panel of the dashboard [uid]. A link to the same dashboard goes back to it. */
internal fun ResolvedLink.Target.leave(
    uid: String,
    onOpenDashboard: (ResolvedLink.Target.OneDashboard) -> Unit,
    onBack: () -> Unit,
    browser: UriHandler,
) {
    if (this is ResolvedLink.Target.OneDashboard && this.uid == uid) {
        onBack()
    } else {
        open(uid, onOpenDashboard, browser)
    }
}

/** The only way of this module to a page outside of the app, because a server chose the [address]. */
internal fun UriHandler.openAddress(address: String) {
    openUri(address)
}
