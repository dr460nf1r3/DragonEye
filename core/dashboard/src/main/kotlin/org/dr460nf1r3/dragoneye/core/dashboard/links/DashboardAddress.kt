package org.dr460nf1r3.dragoneye.core.dashboard.links

import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink.Target.OneDashboard

private val ONE_PANEL = Regex("""[?&]viewPanel=""")

/**
 * The dashboard of the Grafana at [grafanaUrl] that the [address] leads to, or null for any other address. A page with
 * only one panel is one of them, because the app offers it for a panel that it cannot draw.
 */
public fun dashboardAt(
    grafanaUrl: String,
    address: String,
): OneDashboard? =
    address
        .takeUnless(ONE_PANEL::containsMatchIn)
        ?.let { LinkAddresses(grafanaUrl, uid = "").targetOf(it) as? OneDashboard }
