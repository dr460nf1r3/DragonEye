package org.dr460nf1r3.dragoneye.core.dashboard

import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelAnswers
import org.dr460nf1r3.dragoneye.core.dashboard.execution.canHaveLogLines
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.ListedPanel
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelReading
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.toZoneId
import org.dr460nf1r3.dragoneye.core.dashboard.model.zoneOf
import org.dr460nf1r3.dragoneye.core.dashboard.time.DashboardPeriods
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
        private val device: DeviceZone,
    ) : PanelReader {
        override suspend fun panels(
            profile: Profile,
            uid: String,
        ): Outcome<List<ListedPanel>> =
            resolve(profile, uid).then { resolved ->
                val view = viewOf(profile, resolved)
                val period = periods.periodOf(resolved.dashboard)
                val listed =
                    resolved.panels().map { panel ->
                        ListedPanel(panel, hasPossibleLogLines = view.canHaveLogLines(panel, period))
                    }
                Outcome.Success(listed)
            }

        override suspend fun read(
            profile: Profile,
            uid: String,
            panel: PanelKey,
        ): Outcome<PanelReading?> =
            resolve(profile, uid).then { resolved ->
                val found = resolved.panels().find { it.key == panel }
                if (found == null) Outcome.Failure(StackError.NotFound) else read(profile, resolved, found)
            }

        private suspend fun resolve(
            profile: Profile,
            uid: String,
        ): Outcome<ResolvedDashboard> =
            catalog.load(profile, uid).then { dashboard ->
                viewer.resolve(
                    profile = profile,
                    dashboard = dashboard,
                    selection = VariableSelection(),
                    window = dashboard.window,
                )
            }

        private suspend fun read(
            profile: Profile,
            resolved: ResolvedDashboard,
            panel: Panel,
        ): Outcome<PanelReading?> {
            val dashboard = resolved.dashboard
            val answer = answers.answer(panel, viewOf(profile, resolved), periods.periodOf(dashboard))
            return answer.then { (data, _, _, hasLogLines) ->
                val zone = dashboard.zoneOf(panel).toZoneId(device.current())
                Outcome.Success(PanelReading(panel, data, zone).takeUnless { hasLogLines })
            }
        }

        private fun viewOf(
            profile: Profile,
            resolved: ResolvedDashboard,
        ) = DashboardView(
            profile = profile,
            resolved = resolved,
            window = resolved.dashboard.window,
            refresh = null,
            widths = resolved.panels().associate { it.key to WIDTH },
        )

        private fun ResolvedDashboard.panels(): List<Panel> = rows.flatMap { it.panels }
    }
