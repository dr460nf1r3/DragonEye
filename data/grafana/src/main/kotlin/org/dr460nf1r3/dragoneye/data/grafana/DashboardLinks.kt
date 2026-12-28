package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataLink

/** Reads the links of a dashboard. The editor also saves a link whose address is still empty, which is left out. */
internal fun linksOf(dashboard: JsonObject): List<DashboardLink> =
    dashboard.groups("links").mapNotNull { link ->
        targetOf(link)?.let { target ->
            DashboardLink(
                title = link.text("title").orEmpty(),
                target = target,
                hasTime = link.flag("keepTime") == true,
                hasVariables = link.flag("includeVars") == true,
            )
        }
    }

private fun targetOf(link: JsonObject): DashboardLink.Target? =
    if (link.text("type") == "dashboards") {
        DashboardLink.Target.Tagged(link.texts("tags"))
    } else {
        link.filledText("url")?.let(DashboardLink.Target::Address)
    }

/** Reads the links of a panel or of a field. One without an address leads into the web interface and is left out. */
internal fun dataLinksOf(owner: JsonObject): List<DataLink> =
    owner.groups("links").mapNotNull { link ->
        link.filledText("url")?.let { DataLink(title = link.text("title").orEmpty(), url = it) }
    }
