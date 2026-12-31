package org.dr460nf1r3.dragoneye.core.assistant.read

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.assistant.tool.Listing
import org.dr460nf1r3.dragoneye.core.assistant.tool.Meaning
import org.dr460nf1r3.dragoneye.core.assistant.tool.PreparedCall
import org.dr460nf1r3.dragoneye.core.assistant.tool.ResultSize
import org.dr460nf1r3.dragoneye.core.assistant.tool.StepTarget
import org.dr460nf1r3.dragoneye.core.assistant.tool.Tool
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolAnswer
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.dr460nf1r3.dragoneye.core.assistant.tool.orFail
import org.dr460nf1r3.dragoneye.core.assistant.tool.shortLine
import org.dr460nf1r3.dragoneye.core.dashboard.DashboardCatalog
import org.dr460nf1r3.dragoneye.core.dashboard.PanelReader
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary
import org.dr460nf1r3.dragoneye.core.dashboard.model.ListedPanel
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Target
import org.dr460nf1r3.dragoneye.core.model.Profile

internal class FindDashboards(
    private val catalog: DashboardCatalog,
    private val panels: PanelReader,
) : Tool<FindDashboards.Input>(
        ToolName.FIND_DASHBOARDS,
        Input.serializer(),
        "Finds dashboards by a part of their name. With `uid`, it gives the panels of this dashboard with their key " +
            "and their queries, and the variables with the values that read_panel accepts.",
    ) {
    override suspend fun prepare(
        profile: Profile,
        input: Input,
    ): PreparedCall =
        if (input.uid == null) {
            PreparedCall(input.search, StepTarget.Dashboards(input.search)) {
                val found = catalog.search(profile, input.search).orFail()
                Listing<DashboardSummary>(ResultSize.Unit.DASHBOARDS, line = ::lineOf).answer(found)
            }
        } else {
            PreparedCall(input.uid, StepTarget.Dashboard(input.uid)) { panelsOf(profile, input.uid) }
        }

    private suspend fun panelsOf(
        profile: Profile,
        uid: String,
    ): ToolAnswer {
        val list = panels.panels(profile, uid).orFail()
        val resolved = list.view.resolved
        val notes = listOf("Dashboard ${shortLine(resolved.dashboard.title)}") + resolved.variables.map(::lineOf)
        return Listing<ListedPanel>(ResultSize.Unit.PANELS, line = ::lineOf).answer(list.panels, notes)
    }

    private fun lineOf(dashboard: DashboardSummary): String {
        val folder = dashboard.folder?.let { " folder=${shortLine(it)}" }.orEmpty()
        val star = if (dashboard.isStarred) " starred" else ""
        return "- uid=${dashboard.uid} ${shortLine(dashboard.title)}$folder tags=${dashboard.tags}$star"
    }

    private fun lineOf(variable: ResolvedVariable): String {
        val values = variable.options.take(SHOWN_VALUES).joinToString { shortLine(it.value) }
        val left = variable.options.size - SHOWN_VALUES
        val more = if (left > 0) " and $left more" else ""
        return "Variable ${variable.variable.name}: $values$more"
    }

    private fun lineOf(listed: ListedPanel): String {
        val queries = listed.panel.sentTargets.joinToString("; ", transform = ::queryOf)
        val refusal =
            when (listed.refusal) {
                ListedPanel.Refusal.CONFIDENTIAL -> " (read_panel cannot read it, because it can show log lines)"
                ListedPanel.Refusal.TRANSFORMATION -> " (the app does not have one of its transformations)"
                null -> ""
            }
        return "- key=${listed.panel.key.value} ${shortLine(listed.panel.title)}$refusal queries: $queries"
    }

    // Only Prometheus, Loki and similar data sources have an expression.
    private fun queryOf(target: Target): String =
        shortLine(target.expression.ifBlank { "source=${target.sourceUid} ${JsonObject(target.model - "datasource")}" })

    @Serializable
    data class Input(
        @Meaning("A part of the name. Empty gives all dashboards.")
        val search: String = "",
        @Meaning("The UID of one dashboard, for its panels and variables.")
        val uid: String? = null,
    )

    private companion object {
        const val SHOWN_VALUES = 30
    }
}
