package org.dr460nf1r3.dragoneye.core.dashboard

import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelRequests
import org.dr460nf1r3.dragoneye.core.dashboard.execution.canHaveLogLines
import org.dr460nf1r3.dragoneye.core.dashboard.execution.hasLogLines
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.ListedPanel
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelList
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelReading
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.hasLineVariables
import org.dr460nf1r3.dragoneye.core.dashboard.model.toZoneId
import org.dr460nf1r3.dragoneye.core.dashboard.model.zoneOf
import org.dr460nf1r3.dragoneye.core.dashboard.time.DashboardPeriods
import org.dr460nf1r3.dragoneye.core.dashboard.time.invalidPeriod
import org.dr460nf1r3.dragoneye.core.dashboard.variables.variablesBehind
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.then
import javax.inject.Inject

// About the width of the screen of a phone, which decides the number of points in the answer.
private const val WIDTH = 1_000

internal class LivePanelReader
    @Inject
    constructor(
        private val catalog: DashboardCatalog,
        private val viewer: DashboardViewer,
        private val queries: PanelQueries,
        private val requests: PanelRequests,
        private val periods: DashboardPeriods,
        private val device: DeviceZone,
    ) : PanelReader {
        override suspend fun panels(
            profile: Profile,
            uid: String,
            selection: VariableSelection,
        ): Outcome<PanelList> =
            resolve(profile, uid, selection).then { resolved ->
                val view = viewOf(profile, resolved)
                val period = periods.periodOf(resolved.dashboard)
                val listed =
                    resolved.panels().map { panel ->
                        val request = requests.prepare(view, panel, period)?.request
                        val hasLines = request != null && panel.canHaveLogLines(request.targets)
                        ListedPanel(
                            panel = panel,
                            hasPossibleLogLines = hasLines || resolved.dashboard.hasLineVariables,
                            variables = resolved.variablesBehind(panel),
                        )
                    }
                Outcome.Success(PanelList(view, listed))
            }

        override suspend fun read(
            profile: Profile,
            uid: String,
            panel: PanelKey,
            selection: VariableSelection,
        ): Outcome<PanelReading?> =
            resolve(profile, uid, selection).then { resolved ->
                val found = resolved.panels().find { it.key == panel }
                when {
                    found == null -> Outcome.Failure(StackError.NotFound)
                    resolved.dashboard.hasLineVariables -> Outcome.Success(null)
                    else -> read(profile, resolved, found)
                }
            }

        private suspend fun resolve(
            profile: Profile,
            uid: String,
            selection: VariableSelection,
        ): Outcome<ResolvedDashboard> =
            catalog.load(profile, uid).then { dashboard ->
                viewer.resolve(
                    profile = profile,
                    dashboard = dashboard,
                    selection = selection,
                    window = dashboard.window,
                )
            }

        private suspend fun read(
            profile: Profile,
            resolved: ResolvedDashboard,
            panel: Panel,
        ): Outcome<PanelReading?> {
            val dashboard = resolved.dashboard
            val request = requests.prepare(viewOf(profile, resolved), panel, periods.periodOf(dashboard))?.request
            return if (request == null) {
                Outcome.Failure(invalidPeriod(dashboard.window))
            } else {
                val zone = dashboard.zoneOf(panel).toZoneId(device.current())
                queries.run(profile, request).then { data ->
                    val reading = PanelReading(panel, data, zone)
                    Outcome.Success(reading.takeUnless { panel.hasLogLines(request.targets, data) })
                }
            }
        }

        private fun viewOf(
            profile: Profile,
            resolved: ResolvedDashboard,
        ) = DashboardView(profile, resolved, widths = resolved.panels().associate { it.key to WIDTH })

        private fun ResolvedDashboard.panels(): List<Panel> = rows.flatMap { it.panels }
    }
