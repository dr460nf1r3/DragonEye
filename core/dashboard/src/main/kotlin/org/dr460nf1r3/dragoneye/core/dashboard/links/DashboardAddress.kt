package org.dr460nf1r3.dragoneye.core.dashboard.links

import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink.Target.OneDashboard

/** The dashboard of the Grafana at [grafanaUrl] that the [address] leads to, or null for any other address. */
public fun dashboardAt(
    grafanaUrl: String,
    address: String,
): OneDashboard? = LinkAddresses(grafanaUrl, uid = "").targetOf(address) as? OneDashboard
