package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardNotice
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.then
import kotlin.time.Duration

/** The panels of a dashboard and of a row in the classic form. */
internal const val PANELS: String = "panels"

/**
 * Reads a dashboard in the classic form or in the v2 form. The newer API has the UID outside of the dashboard, and both
 * APIs also give a dashboard of the v2 form in the classic one, but without its sections.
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
    ): Outcome<Dashboard> = parse(DashboardAnswer(answer), isStarred)

    fun parse(
        answer: DashboardAnswer,
        isStarred: Boolean,
    ): Outcome<Dashboard> =
        decode<JsonObject>(answer.text, subject = "The dashboard").then { root ->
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
                    val variables = variablesOf(dashboard, answer)
                    val read = dashboardOf(source = dashboard, uid = uid, title = title, variables = variables)
                    Outcome.Success(
                        read.copy(
                            isStarred = isStarred,
                            notices = answer.notices + read.notices,
                            annotationRights = answer.annotationRights,
                            hasAccountNames = ACCOUNT_NAME.containsMatchIn(answer.text + answer.shared),
                        ),
                    )
                }
            }
        }

    // The variables of the organization and of the folder are in front of the ones of the dashboard.
    private fun variablesOf(
        dashboard: JsonObject,
        answer: DashboardAnswer,
    ): List<Variable> {
        val classic = dashboard.group("templating").groups("list")
        val own = classic + dashboard.groups("variables").map(::classicVariable)
        val ownNames = own.mapNotNullTo(mutableSetOf()) { it.text("name") }
        val shared =
            answer.choice
                ?.pick(answer.shared, ownNames)
                .orEmpty()
                .map(::classicVariable)
        return variables.parseAll(shared) + variables.parseAll(own)
    }

    private fun dashboardOf(
        source: JsonObject,
        uid: String,
        title: String,
        variables: List<Variable>,
    ): Dashboard {
        val hasSections = LAYOUT in source
        val settings = if (hasSections) classicSettings(source) else source
        val time = settings.group("time")
        val panels = PanelParser(names.with(variables), hasLoki)
        val budget = PanelBudget()
        val rows =
            if (hasSections) {
                val elements = source.group("elements")
                SectionReader(panels = panels, variables = this.variables, elements = elements, budget = budget)
                    .rowsOf(source.group(LAYOUT))
            } else {
                RowReader(panels, budget).rowsOf(source.groups(PANELS))
            }
        return Dashboard(
            uid = uid,
            title = title,
            window = TimeWindow(from = time.filledText("from") ?: "now-6h", to = time.filledText("to") ?: "now"),
            refresh = settings.filledText("refresh")?.let(Duration::parseOrNull)?.takeIf { it.isPositive() },
            timeZone = zoneOf(settings.text("timezone").orEmpty()),
            variables = variables,
            rows = rows,
            isStarred = false,
            notices = setOfNotNull(DashboardNotice.TOO_MANY_PANELS.takeIf { budget.isExceeded }),
            links = linksOf(settings),
            calendar = calendarOf(settings),
            scrapeIntervals = names.scrapeIntervals,
            sourceTypes = names.types,
            annotations = annotations.parse(source),
        )
    }

    // Before schema version 16 the panels were in a list of rows and had no position.
    private fun JsonObject.hasOldRows() = PANELS !in this && groups("rows").isNotEmpty()

    private fun oldRows(
        uid: String,
        version: String,
    ) = "The dashboard $uid has schema version $version. Save it one time in Grafana to convert it"

    private companion object {
        const val LAYOUT = "layout"

        val ACCOUNT_NAME = Regex("""__(?:user|org|namespace)(?![A-Za-z0-9_])""")
    }
}
