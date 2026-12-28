package org.dr460nf1r3.dragoneye.core.dashboard.kept

import org.dr460nf1r3.dragoneye.core.dashboard.DashboardCatalog
import org.dr460nf1r3.dragoneye.core.dashboard.DashboardRefresh
import org.dr460nf1r3.dragoneye.core.dashboard.DashboardViewer
import org.dr460nf1r3.dragoneye.core.dashboard.PanelQueries
import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelAnswers
import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelFill
import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelResults
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.time.DashboardPeriods
import org.dr460nf1r3.dragoneye.core.kept.KeptStore
import org.dr460nf1r3.dragoneye.core.kept.KeptWriter
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.isOfOneRequest
import org.dr460nf1r3.dragoneye.core.model.then
import java.time.Duration
import javax.inject.Inject

/** Each run has its own results, because the ones of the app belong to the dashboard on the screen. */
internal class LiveDashboardRefresh
    @Inject
    constructor(
        private val catalog: DashboardCatalog,
        private val viewer: DashboardViewer,
        private val queries: PanelQueries,
        private val kept: KeptStore,
        private val writer: KeptWriter,
        private val periods: DashboardPeriods,
    ) : DashboardRefresh {
        override suspend fun refresh(
            profile: Profile,
            uid: String,
        ): Outcome<Unit> {
            val last = kept.read(profile, KEPT_DASHBOARD, uid)?.value
            val resolved =
                catalog.load(profile, uid).then { dashboard ->
                    viewer.resolve(
                        profile = profile,
                        dashboard = dashboard,
                        selection = last?.choices() ?: VariableSelection(),
                        window = dashboard.window,
                    )
                }
            return resolved.then { fill(viewOf(profile, it), last) }
        }

        private suspend fun fill(
            view: DashboardView,
            last: DashboardSnapshot?,
        ): Outcome<Unit> {
            val results = PanelResults()
            last?.let { results.remember(view.profile, it) }
            results.open(view)
            val errors = mutableListOf<StackError>()
            var isAnswered = false
            val end =
                PanelFill(PanelAnswers(queries, results), results, periods).run(
                    view = view,
                    pause = Duration.ZERO,
                    isEnd = { error -> errors.add(error) && !error.isOfOneRequest },
                    onResult = { isAnswered = true },
                )
            val failure = end ?: errors.firstOrNull().takeUnless { isAnswered }
            if (failure == null) SnapshotWriter(writer, results, periods).save(view)
            return failure?.let { Outcome.Failure(it) } ?: Outcome.Success(Unit)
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
    widths = emptyMap(),
)

// A variable that has the value of the dashboard follows a later change of the dashboard.
private fun DashboardSnapshot.choices(): VariableSelection =
    VariableSelection(
        resolved.variables.filter { it.value != it.variable.saved }.associate { it.variable.name to it.value },
    )
