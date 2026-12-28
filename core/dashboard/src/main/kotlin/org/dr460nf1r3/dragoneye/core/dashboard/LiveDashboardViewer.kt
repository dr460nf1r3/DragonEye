package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.flow.Flow
import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelExecution
import org.dr460nf1r3.dragoneye.core.dashboard.links.linksOf
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataPoint
import org.dr460nf1r3.dragoneye.core.dashboard.model.EarlierResolution
import org.dr460nf1r3.dragoneye.core.dashboard.model.OpenDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelExpression
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.time.DashboardPeriods
import org.dr460nf1r3.dragoneye.core.dashboard.variables.DashboardResolution
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import javax.inject.Inject

internal class LiveDashboardViewer
    @Inject
    constructor(
        private val catalog: DashboardCatalog,
        private val snapshots: SnapshotStore,
        private val resolution: DashboardResolution,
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
                resolution.complete(
                    DashboardResolution.Request(
                        profile = profile,
                        dashboard = dashboard,
                        selection = selection,
                        window = window,
                        earlier = earlier,
                    ),
                )
            }

        override fun resolutions(
            profile: Profile,
            dashboard: Dashboard,
            selection: VariableSelection,
            window: TimeWindow,
            earlier: EarlierResolution?,
        ): Flow<Outcome<ResolvedDashboard>> =
            threads.calculate(
                resolution.steps(
                    DashboardResolution.Request(
                        profile = profile,
                        dashboard = dashboard,
                        selection = selection,
                        window = window,
                        earlier = earlier,
                    ),
                ),
            )

        override fun panels(view: DashboardView): Flow<Map<PanelKey, PanelState>> =
            threads.calculate(execution.run(view))

        override suspend fun expressions(
            view: DashboardView,
            panel: PanelKey,
        ): List<PanelExpression> = threads.calculate { execution.expressionsOf(view, panel) }

        override suspend fun links(
            view: DashboardView,
            panel: PanelKey,
            point: DataPoint?,
        ): List<ResolvedLink> =
            threads.calculate { view.linksOf(panel, point, periods.periodOf(view.resolved.dashboard)) }
    }
