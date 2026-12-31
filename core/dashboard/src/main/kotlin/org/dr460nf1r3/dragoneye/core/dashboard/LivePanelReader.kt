package org.dr460nf1r3.dragoneye.core.dashboard

import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelAnswers
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.ListedPanel
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelList
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelReading
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.hasLineVariables
import org.dr460nf1r3.dragoneye.core.dashboard.time.DashboardPeriods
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
        private val answers: PanelAnswers,
        private val periods: DashboardPeriods,
        private val threads: CalculationThreads,
    ) : PanelReader {
        override suspend fun panels(
            profile: Profile,
            uid: String,
            selection: VariableSelection,
            window: TimeWindow?,
        ): Outcome<PanelList> =
            resolving(profile = profile, uid = uid, selection = selection, window = window) { resolved ->
                val view = viewOf(profile, resolved)
                val period = periods.periodOf(resolved.dashboard)
                val listed =
                    resolved.panels().map { panel ->
                        ListedPanel(
                            panel = panel,
                            refusal = answers.refusalOf(panel, view, period),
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
            window: TimeWindow?,
        ): Outcome<PanelReading?> =
            resolving(profile = profile, uid = uid, selection = selection, window = window) { resolved ->
                val found = resolved.panels().find { it.key == panel }
                when {
                    found == null -> Outcome.Failure(StackError.NotFound)
                    resolved.dashboard.hasLineVariables -> Outcome.Success(null)
                    else -> read(profile, resolved, found)
                }
            }

        private suspend fun <T> resolving(
            profile: Profile,
            uid: String,
            selection: VariableSelection,
            window: TimeWindow?,
            answer: suspend (ResolvedDashboard) -> Outcome<T>,
        ): Outcome<T> =
            threads.calculate {
                val resolved =
                    catalog.load(profile, uid).then { loaded ->
                        val dashboard = loaded.copy(window = window ?: loaded.window)
                        viewer.resolve(
                            profile = profile,
                            dashboard = dashboard,
                            selection = selection,
                            window = dashboard.window,
                        )
                    }
                resolved.then { answer(it) }
            }

        private suspend fun read(
            profile: Profile,
            resolved: ResolvedDashboard,
            panel: Panel,
        ): Outcome<PanelReading?> {
            val dashboard = resolved.dashboard
            val answer = answers.answer(panel, viewOf(profile, resolved), periods.periodOf(dashboard))
            return answer.then { found ->
                val zone = periods.zoneOf(dashboard, panel)
                val reading = PanelReading(panel = panel, data = found.data, zone = zone, range = found.range)
                Outcome.Success(reading.takeUnless { found.isConfidential })
            }
        }

        private fun viewOf(
            profile: Profile,
            resolved: ResolvedDashboard,
        ) = DashboardView(profile, resolved, widths = resolved.panels().associate { it.key to WIDTH })

        private fun ResolvedDashboard.panels(): List<Panel> = rows.flatMap { it.panels }
    }
