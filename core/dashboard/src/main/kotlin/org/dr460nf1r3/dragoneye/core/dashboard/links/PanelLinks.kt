package org.dr460nf1r3.dragoneye.core.dashboard.links

import org.dr460nf1r3.dragoneye.core.dashboard.execution.panel
import org.dr460nf1r3.dragoneye.core.dashboard.execution.valuesFor
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.PointNames
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.label
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.plain
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataPoint
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.dashboard.time.QueryPeriod

/** The links of a panel, or the ones of the [point] in it. A link that leads nowhere is left out. */
internal fun DashboardView.linksOf(
    key: PanelKey,
    point: DataPoint?,
    period: QueryPeriod,
): List<ResolvedLink> {
    val panel = resolved.panel(key)
    val values = panel?.let { valuesFor(it, period) } ?: return emptyList()
    val addresses = LinkAddresses(grafanaUrl = profile.grafanaUrl, uid = resolved.dashboard.uid)
    val names = point?.let(::PointNames)
    val all = if (names == null) values else values.withPoint(names)
    return (point?.links ?: panel.links).mapNotNull { link ->
        val url = all.plain(link.url)
        addresses.targetOf(url)?.let { ResolvedLink(title = all.label(link.title).ifBlank { url }, target = it) }
    }
}
