package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.flow.Flow
import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelExecution
import org.dr460nf1r3.dragoneye.core.dashboard.execution.expressionsOf
import org.dr460nf1r3.dragoneye.core.dashboard.execution.logsOf
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.Globals
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.Interpolation
import org.dr460nf1r3.dragoneye.core.dashboard.links.LinkAddresses
import org.dr460nf1r3.dragoneye.core.dashboard.links.LinkResolution
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.EarlierResolution
import org.dr460nf1r3.dragoneye.core.dashboard.model.OpenDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelExpression
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelLogs
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.time.DashboardPeriods
import org.dr460nf1r3.dragoneye.core.dashboard.time.invalidPeriod
import org.dr460nf1r3.dragoneye.core.dashboard.variables.KeptVariables
import org.dr460nf1r3.dragoneye.core.dashboard.variables.RepeatExpansion
import org.dr460nf1r3.dragoneye.core.dashboard.variables.VariableResolution
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import javax.inject.Inject

internal class LiveDashboardViewer
    @Inject
    constructor(
        private val catalog: DashboardCatalog,
        private val snapshots: SnapshotStore,
        private val variables: VariableResolution,
        private val execution: PanelExecution,
        private val periods: DashboardPeriods,
        private val threads: CalculationThreads,
    ) : DashboardViewer {
        override suspend fun open(
            profile: Profile,
            uid: String,
        ): Outcome<OpenDashboard> =
            when (val loaded = catalog.load(profile, uid)) {
                is Outcome.Success -> {
                    Outcome.Success(OpenDashboard.Live(loaded.value))
                }

                is Outcome.Failure -> {
                    val snapshot = if (loaded.error.isOutage) snapshots.read(profile.id, uid) else null
                    snapshot?.let { Outcome.Success(OpenDashboard.Snapshot(it)) } ?: loaded
                }
            }

        override suspend fun resolve(
            profile: Profile,
            dashboard: Dashboard,
            selection: VariableSelection,
            window: TimeWindow,
            earlier: EarlierResolution?,
        ): Outcome<ResolvedDashboard> =
            threads.calculate {
                val period = periods.periodOf(dashboard)
                val range = period.rangeOf(window)
                if (range == null) {
                    Outcome.Failure(invalidPeriod(window))
                } else {
                    val globals = Globals.forDashboard(dashboard, range, period.zone)
                    val scope =
                        VariableResolution.Scope(
                            profile = profile,
                            range = range,
                            selection = selection,
                            globals = globals.withRange(range),
                            scrapeIntervals = dashboard.scrapeIntervals,
                            kept = KeptVariables(earlier, selection, window),
                        )
                    when (val resolved = variables.resolve(dashboard.variables, scope)) {
                        is Outcome.Failure -> {
                            resolved
                        }

                        is Outcome.Success -> {
                            val addresses = LinkAddresses(grafanaUrl = profile.grafanaUrl, uid = dashboard.uid)
                            val links =
                                LinkResolution(
                                    addresses = addresses,
                                    variables = resolved.value,
                                    globals = globals,
                                    window = window,
                                )
                            Outcome.Success(
                                expand(
                                    dashboard = dashboard,
                                    variables = resolved.value,
                                    globals = globals,
                                    links = links,
                                ),
                            )
                        }
                    }
                }
            }

        override fun panels(view: DashboardView): Flow<Map<PanelKey, PanelState>> =
            threads.calculate(execution.run(view))

        override fun expressions(
            view: DashboardView,
            panel: PanelKey,
        ): List<PanelExpression> = view.expressionsOf(panel, periods.periodOf(view.resolved.dashboard))

        override fun logs(
            view: DashboardView,
            panel: PanelKey,
        ): List<PanelLogs> = view.logsOf(panel, periods.periodOf(view.resolved.dashboard))

        private fun expand(
            dashboard: Dashboard,
            variables: List<ResolvedVariable>,
            globals: Globals,
            links: LinkResolution,
        ): ResolvedDashboard =
            ResolvedDashboard(
                dashboard = dashboard,
                variables = variables,
                rows = RepeatExpansion(Interpolation(variables, globals)).expand(dashboard.rows),
                links = dashboard.links.mapNotNull(links::resolve),
            )
    }
