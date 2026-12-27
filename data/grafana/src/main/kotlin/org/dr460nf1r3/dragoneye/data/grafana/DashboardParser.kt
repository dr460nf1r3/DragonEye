package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardZone
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.Row
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.then
import java.time.ZoneId
import kotlin.time.Duration

/**
 * Reads the answer of `/api/dashboards/uid`, or of the newer API, which has the UID outside of the dashboard. Grafana
 * also gives a dashboard of schema v2 in this classic form.
 */
internal class DashboardParser(
    names: DataSourceNames,
) {
    private val panels = PanelParser(names)
    private val variables = VariableParser(names)

    fun parse(
        answer: String,
        isStarred: Boolean,
    ): Outcome<Dashboard> =
        decode<JsonObject>(answer, subject = "The dashboard").then { root ->
            val dashboard = if ("spec" in root) root.group("spec") else root.group("dashboard")
            val uid = dashboard.filledText("uid") ?: root.group("metadata").filledText("name")
            val title = dashboard.text("title")
            when {
                dashboard.isEmpty() -> {
                    malformed("The answer has no dashboard")
                }

                uid == null -> {
                    malformed("The dashboard has no uid")
                }

                title == null -> {
                    malformed("The dashboard $uid has no title")
                }

                dashboard.hasOldRows() -> {
                    malformed(oldRows(uid, dashboard.text("schemaVersion").orEmpty()))
                }

                else -> {
                    Outcome
                        .Success(dashboardOf(source = dashboard, uid = uid, title = title, isStarred = isStarred))
                }
            }
        }

    private fun dashboardOf(
        source: JsonObject,
        uid: String,
        title: String,
        isStarred: Boolean,
    ): Dashboard {
        val time = source.group("time")
        return Dashboard(
            uid = uid,
            title = title,
            window = TimeWindow(from = time.filledText("from") ?: "now-6h", to = time.filledText("to") ?: "now"),
            refresh = source.filledText("refresh")?.let(Duration::parseOrNull)?.takeIf { it.isPositive() },
            timeZone = zoneOf(source.text("timezone").orEmpty()),
            variables = source.group("templating").groups("list").mapNotNull(variables::parse),
            rows = rowsOf(source.groups(PANELS)),
            isStarred = isStarred,
            links = linksOf(source),
        )
    }

    private fun rowsOf(panels: List<JsonObject>): List<Row> {
        val keys = UniqueNames(unnamed = "panel")
        return panels.inGridOrder().fold(emptyList()) { rows, item ->
            val last = rows.lastOrNull()
            when {
                item.text("type") == "row" -> rows + rowOf(item, keys)
                last == null || last.isCollapsed -> rows + untitledRow(panelOf(item, keys))
                else -> rows.dropLast(1) + last.copy(panels = last.panels + panelOf(item, keys))
            }
        }
    }

    private fun rowOf(
        row: JsonObject,
        keys: UniqueNames,
    ) = Row(
        title = row.text("title").orEmpty(),
        isCollapsed = row.flag("collapsed") == true,
        repeat = row.filledText("repeat"),
        panels = row.groups(PANELS).inGridOrder().map { panelOf(it, keys) },
    )

    private fun untitledRow(panel: Panel) =
        Row(title = null, isCollapsed = false, repeat = null, panels = listOf(panel))

    private fun panelOf(
        panel: JsonObject,
        keys: UniqueNames,
    ) = panels.parse(panel, PanelKey(keys.next(panel.text("id"))))

    private fun List<JsonObject>.inGridOrder() = sortedWith(compareBy({ it.gridPosition().y }, { it.gridPosition().x }))

    // Before schema version 16 the panels were in a list of rows and had no position.
    private fun JsonObject.hasOldRows() = PANELS !in this && groups("rows").isNotEmpty()

    private fun oldRows(
        uid: String,
        version: String,
    ) = "The dashboard $uid has schema version $version. Save it one time in Grafana to convert it"

    private fun zoneOf(name: String): DashboardZone {
        val id = if (name == "utc") "UTC" else name
        return if (id in ZoneId.getAvailableZoneIds()) DashboardZone.Fixed(id) else DashboardZone.Device
    }

    private companion object {
        const val PANELS = "panels"
    }
}
