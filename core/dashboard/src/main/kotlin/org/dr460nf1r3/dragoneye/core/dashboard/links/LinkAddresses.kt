package org.dr460nf1r3.dragoneye.core.dashboard.links

import org.dr460nf1r3.dragoneye.core.dashboard.model.LinkBase
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.model.isWebAddress

/** Tells the addresses of dashboards in the Grafana at [grafanaUrl] from all others. */
internal class LinkAddresses(
    grafanaUrl: String,
    uid: String,
) {
    /** The dashboard that has the links. */
    val base: LinkBase = LinkBase(grafanaUrl = grafanaUrl.trimEnd('/'), uid = uid)
    private val grafana = parse(base.grafanaUrl)

    /** Other schemes than the ones of the web can start any app on the device, so they are refused. */
    fun targetOf(url: String): ResolvedLink.Target {
        val address = parse(base.absolute(url))?.takeIf { it.isOfWeb }
        return address?.let { grafana?.pageAt(it)?.dashboardAfter(DASHBOARD_PATH) ?: pageAt(it.toString()) }
            ?: ResolvedLink.Target.Refused(url)
    }

    private fun pageAt(address: String) = ResolvedLink.Target.Browser(address).takeIf { isWebAddress(address) }
}

/** The [url] with the address of Grafana before it, if it has only a path. */
internal fun LinkBase.absolute(url: String): String {
    val path = parse(grafanaUrl)?.rawPath.orEmpty()
    val isInside = url == path || url.startsWith("$path/")
    return when {
        url.startsWith("?") -> "$grafanaUrl$DASHBOARD_PATH$uid$url"
        url.startsWith("/") -> grafanaUrl + if (isInside) url.removePrefix(path) else url
        else -> url
    }
}
