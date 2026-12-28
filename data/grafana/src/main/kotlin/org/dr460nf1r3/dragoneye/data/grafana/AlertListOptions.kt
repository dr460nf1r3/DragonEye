package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent.Order
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent.Origin
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent.State
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent.View
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent

private const val GRAFANA_SOURCE = "-- Grafana --"

/** The `options` of an alert list. An option that is not set has the default of Grafana. */
internal fun alertListOf(options: JsonObject): AlertListContent {
    val standard = AlertListContent()
    val isGrouped = options.text("groupMode") == "custom"
    return AlertListContent(
        view =
            when {
                options.text("viewMode") == "stat" -> View.NUMBER
                isGrouped -> View.GROUPS
                options.flag("showInstances") == true -> View.RULES_AND_ALERTS
                else -> View.RULES
            },
        limit = options.whole("maxItems") ?: standard.limit,
        order = options.whole("sortOrder")?.let { Order.entries.getOrNull(it - 1) } ?: standard.order,
        isOfDashboard = options.flag("dashboardAlerts") == true,
        name = options.text("alertName").orEmpty(),
        matchers = options.text("alertInstanceLabelFilter").orEmpty(),
        states = statesOf(options.group("stateFilter")),
        hasQuietRules = options.flag("showInactiveAlerts") == true,
        groups = options.texts("groupBy"),
        origin = originOf(options),
    )
}

// Older versions of Grafana call the state "normal" of today "inactive".
private fun statesOf(filter: JsonObject): Set<State> =
    setOfNotNull(
        State.FIRING.takeIf { filter.flag("firing") != false },
        State.PENDING.takeIf { filter.flag("pending") != false },
        State.INACTIVE.takeIf { filter.flag("normal") == true || filter.flag("inactive") == true },
    )

private fun originOf(options: JsonObject): Origin {
    val source = options.filledText("datasource")
    val folder = options.group("folder")
    return when {
        source == GRAFANA_SOURCE -> Origin.Grafana
        source != null -> Origin.Source(source)
        folder.filledText("uid") != null -> Origin.Folder(folder.text("title").orEmpty())
        else -> Origin.Any
    }
}

/** An alert list has the name of its data source, and the profile has the UID. */
internal fun PanelContent.withSourceUid(names: DataSourceNames): PanelContent {
    val origin = (this as? AlertListContent)?.origin
    return if (origin is Origin.Source) copy(origin = origin.copy(uid = names.uidOf(origin.name))) else this
}
