package org.dr460nf1r3.dragoneye.core.dashboard.variables

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.flow.map
import org.dr460nf1r3.dragoneye.core.dashboard.AccountSource
import org.dr460nf1r3.dragoneye.core.dashboard.CalculationThreads
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.Interpolation
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.globalsOf
import org.dr460nf1r3.dragoneye.core.dashboard.links.LinkAddresses
import org.dr460nf1r3.dragoneye.core.dashboard.links.LinkResolution
import org.dr460nf1r3.dragoneye.core.dashboard.model.Account
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.EarlierResolution
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.SectionKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.time.DashboardPeriods
import org.dr460nf1r3.dragoneye.core.dashboard.time.invalidPeriod
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.then
import javax.inject.Inject

/** Puts the values of the variables into a dashboard, and makes the copies of its repeats. */
internal class DashboardResolution
    @Inject
    constructor(
        private val variables: VariableResolution,
        private val accounts: AccountSource,
        private val periods: DashboardPeriods,
        private val threads: CalculationThreads,
        private val logger: Logger,
    ) {
        /** Gives the dashboard again each time that a variable has its options. The last one is complete. */
        fun steps(request: Request): Flow<Outcome<ResolvedDashboard>> =
            flow {
                when (val scope = scopeOf(request)) {
                    is Outcome.Failure -> {
                        emit(scope)
                    }

                    is Outcome.Success -> {
                        val steps = variables.steps(request.dashboard.variables, scope.value.variables)
                        emitAll(steps.conflate().map { found -> found.then { expanded(it, scope.value) } })
                    }
                }
            }

        suspend fun complete(request: Request): Outcome<ResolvedDashboard> =
            scopeOf(request).then { scope ->
                variables.steps(request.dashboard.variables, scope.variables).last().then { expanded(it, scope) }
            }

        private suspend fun scopeOf(request: Request): Outcome<Scope> {
            val dashboard = request.dashboard
            val period = periods.periodOf(dashboard)
            val range = period.rangeOf(request.window)
            val empty =
                ResolvedDashboard(
                    dashboard = dashboard,
                    variables = emptyList(),
                    rows = emptyList(),
                    account = accountOf(request),
                )
            val globals =
                globalsOf(profile = request.profile, resolved = empty, window = request.window, period = period)
            return if (range == null || globals == null) {
                Outcome.Failure(invalidPeriod(request.window))
            } else {
                val variables =
                    VariableResolution.Scope(
                        profile = request.profile,
                        dashboard = dashboard,
                        range = range,
                        globals = globals.withRange(range),
                        kept = KeptVariables(request.earlier, request.selection, request.window),
                    )
                Outcome.Success(Scope(request, variables, empty))
            }
        }

        // The dashboard is still useful without the name of the user, so a failure is only in the log.
        private suspend fun accountOf(request: Request): Account? {
            val known = request.earlier?.run { resolved.account }
            return if (known != null || !request.dashboard.hasAccountNames) {
                known
            } else {
                when (val found = accounts.account(request.profile)) {
                    is Outcome.Success -> {
                        found.value
                    }

                    is Outcome.Failure -> {
                        logger.warn("The names of the login are not available, so they stay in the texts")
                        null
                    }
                }
            }
        }

        private suspend fun expanded(
            found: List<ResolvedVariable>,
            scope: Scope,
        ): Outcome<ResolvedDashboard> {
            val request = scope.request
            val conditions = ConditionCheck(scope.variables.range, threads, scope.variables.steps)
            val sections =
                SectionExpansion(
                    resolution = variables,
                    conditions = conditions,
                    scope = scope.variables,
                    keptIn = request::keptIn,
                )
            return sections.expand(found).then { expansion ->
                val values = Interpolation(found, scope.variables.globals)
                val addresses = LinkAddresses(request.profile.grafanaUrl, uid = request.dashboard.uid)
                val links =
                    LinkResolution(addresses = addresses, variables = found, values = values, window = request.window)
                Outcome.Success(
                    scope.empty.copy(
                        variables = found,
                        rows = expansion.rows,
                        links = request.dashboard.links.map(links::resolve),
                        sections = expansion.variables,
                        waiting = expansion.waiting,
                        hasTooManyCopies = expansion.hasTooManyCopies,
                    ),
                )
            }
        }

        class Request(
            val profile: Profile,
            val dashboard: Dashboard,
            val selection: VariableSelection,
            val window: TimeWindow,
            val earlier: EarlierResolution?,
        ) {
            fun keptIn(section: SectionKey) =
                KeptVariables(
                    earlier = earlier,
                    selection = selection,
                    window = window,
                    section = section,
                )
        }

        private data class Scope(
            val request: Request,
            val variables: VariableResolution.Scope,
            val empty: ResolvedDashboard,
        )
    }
