package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.flow.Flow
import org.dr460nf1r3.dragoneye.core.dashboard.events.EventExecution
import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelDetails
import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelExecution
import org.dr460nf1r3.dragoneye.core.dashboard.execution.panelsAsIn
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardEvents
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.EarlierResolution
import org.dr460nf1r3.dragoneye.core.dashboard.model.EventRequest
import org.dr460nf1r3.dragoneye.core.dashboard.model.OpenDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelExpression
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelLinks
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelLogs
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.variables.DashboardResolution
import org.dr460nf1r3.dragoneye.core.kept.FeedReading
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import javax.inject.Inject

internal class LiveDashboardViewer
    @Inject
    constructor(
        private val opening: DashboardOpening,
        private val resolution: DashboardResolution,
        private val details: PanelDetails,
        private val execution: PanelExecution,
        private val events: EventExecution,
        private val threads: CalculationThreads,
    ) : DashboardViewer {
        override fun open(
            profile: Profile,
            uid: String,
        ): Flow<FeedReading<OpenDashboard>> = opening.readings(profile, uid)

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

        override suspend fun samePanels(
            view: DashboardView,
            earlier: DashboardView,
        ): Set<PanelKey> = threads.calculate { view.panelsAsIn(earlier) }

        override fun events(request: EventRequest): Flow<DashboardEvents> = threads.calculate(events.run(request))

        override suspend fun expressions(
            view: DashboardView,
            panel: PanelKey,
        ): List<PanelExpression> = threads.calculate { details.expressionsOf(view, panel) }

        override suspend fun links(
            view: DashboardView,
            panel: PanelKey,
        ): PanelLinks? = threads.calculate { details.linksOf(view, panel) }

        override suspend fun logs(
            view: DashboardView,
            panel: PanelKey,
        ): List<PanelLogs> = threads.calculate { details.logsOf(view, panel) }
    }
