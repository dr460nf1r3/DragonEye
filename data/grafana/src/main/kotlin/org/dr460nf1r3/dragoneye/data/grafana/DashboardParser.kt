package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.then
import kotlin.time.Duration

/**
 * Reads the answer of `/api/dashboards/uid`, or of the newer API, which has the UID outside of the dashboard. Grafana
 * also gives a dashboard of schema v2 in this classic form.
 */
internal class DashboardParser(
    private val names: DataSourceNames,
    private val hasLoki: Boolean,
) {
    private val variables = VariableParser(names)
    private val annotations = AnnotationQueryParser(names)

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
        val variables = source.group("templating").groups("list").mapNotNull(variables::parse)
        return Dashboard(
            uid = uid,
            title = title,
            window = TimeWindow(from = time.filledText("from") ?: "now-6h", to = time.filledText("to") ?: "now"),
            refresh = source.filledText("refresh")?.let(Duration::parseOrNull)?.takeIf { it.isPositive() },
            timeZone = zoneOf(source.text("timezone").orEmpty()),
            variables = variables,
            rows = PanelRows(PanelParser(names.with(variables), hasLoki)).parse(source.groups(PANELS)),
            isStarred = isStarred,
            links = linksOf(source),
            calendar = calendarOf(source),
            scrapeIntervals = names.scrapeIntervals,
            annotations = annotations.parse(source),
        )
    }

    // Before schema version 16 the panels were in a list of rows and had no position.
    private fun JsonObject.hasOldRows() = PANELS !in this && groups("rows").isNotEmpty()

    private fun oldRows(
        uid: String,
        version: String,
    ) = "The dashboard $uid has schema version $version. Save it one time in Grafana to convert it"
}
