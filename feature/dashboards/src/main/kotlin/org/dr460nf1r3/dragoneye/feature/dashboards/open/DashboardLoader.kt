package org.dr460nf1r3.dragoneye.feature.dashboards.open

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.transform
import kotlinx.coroutines.flow.transformLatest
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.auth.loginNames
import org.dr460nf1r3.dragoneye.core.auth.owner.ScreenOwner
import org.dr460nf1r3.dragoneye.core.dashboard.DashboardViewer
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot
import org.dr460nf1r3.dragoneye.core.dashboard.model.EarlierResolution
import org.dr460nf1r3.dragoneye.core.dashboard.model.OpenDashboard.Live
import org.dr460nf1r3.dragoneye.core.dashboard.model.OpenDashboard.Snapshot
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.OwnProfile
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.isRefusal
import javax.inject.Inject
import kotlin.time.Duration

/** Loads a dashboard of the active profile, and its variables again after each choice of the user. */
internal class DashboardLoader
    @Inject
    constructor(
        private val viewer: DashboardViewer,
        private val own: OwnProfile,
        private val sessions: Sessions,
        private val choices: KeptChoices,
        private val recent: RecentDashboards,
    ) {
        /**
         * Asks the server again when an attempt of [asks], the owner of the choices or the profile changes. A permitted
         * feed is no change.
         */
        fun load(
            uid: String,
            dashboard: OpenDashboard,
            asks: LoadRequests,
        ): Flow<LoadedDashboard> =
            own.profile.map { it?.copy(feedHosts = emptySet()) }.distinctUntilChanged().flatMapLatest { profile ->
                if (profile == null) {
                    dashboard.forget()
                    flowOf(LoadedDashboard.Failed(StackError.NotFound))
                } else {
                    combine(owner(profile), asks.attempts, ::Pair).flatMapLatest { (owner, _) ->
                        dashboard.noteOwner(owner)
                        val load =
                            ProfileLoad(profile = profile, uid = uid, dashboard = dashboard, refreshes = asks.refreshes)
                        recent
                            .noting(profile, uid, load.states())
                            .onEach { state -> if (state is LoadedDashboard.Ready) dashboard.shown = state }
                    }
                }
            }

        private fun owner(profile: Profile): Flow<ScreenOwner> =
            sessions
                .loginNames(profile.id)
                .map { user -> ScreenOwner(profile = profile.id, server = profile.grafanaUrl, user = user) }

        private inner class ProfileLoad(
            private val profile: Profile,
            private val uid: String,
            private val dashboard: OpenDashboard,
            private val refreshes: Flow<Int>,
        ) {
            private val kept get() = dashboard.loaded?.takeIf { it.profile == profile }

            fun states(): Flow<LoadedDashboard> =
                flow {
                    val ready = kept
                    if (ready == null || dashboard.isOutdated) open() else emitAll(resolved(ready.resolved.dashboard))
                }

            private suspend fun FlowCollector<LoadedDashboard>.open() {
                viewer.open(profile, uid).collect { reading ->
                    val problem = reading.problem
                    val last = reading.last?.value
                    when {
                        problem != null -> {
                            emit(failed(problem))
                        }

                        last is Live -> {
                            dashboard.opening += 1
                            dashboard.isOutdated = false
                            val given = dashboard.choices.value.selection
                            val selection = choices.startOf(profile, last.dashboard, given)
                            dashboard.change { it.copy(selection = selection) }
                            emitAll(resolved(last.dashboard))
                        }

                        else -> {
                            if (kept == null &&
                                last is Snapshot
                            ) {
                                val ready = last.snapshot.toReady(profile, dashboard.opening)
                                ready.savedResults()?.let { dashboard.panels = it }
                                keep(ready)
                            }
                            emit(kept?.copy(isLoading = true) ?: LoadedDashboard.Loading)
                        }
                    }
                }
            }

            private fun resolved(source: Dashboard): Flow<LoadedDashboard> =
                dashboard.choices
                    .map { choices -> choices.requestFor(source) }
                    .distinctUntilChanged()
                    .transformLatest { request ->
                        val last = kept?.takeIf { ready -> ready.snapshot == null }
                        if (last != null && last.answers(request)) {
                            emit(last)
                        } else {
                            emit(kept?.copy(isLoading = true) ?: LoadedDashboard.Loading)
                            emitAll(
                                resolve(
                                    request,
                                    last?.takeIf { ready -> ready.canContinue(request, dashboard.opening) },
                                ),
                            )
                        }
                        if (request.hasTimeVariables) emitAll(refreshed(request))
                    }

            // The panels have their own refresh. They only start again if a variable has something new, and they show
            // the error of an outage.
            private fun refreshed(request: ResolutionRequest): Flow<LoadedDashboard> =
                merge(refreshes.drop(1), ticks(request.refresh)).transform {
                    val last = kept?.takeIf { ready -> ready.snapshot == null && ready.answers(request) }
                    val answer = last?.let { ready -> request.answers(ready, isRefresh = true).last() }
                    val found = (answer as? Outcome.Success)?.run { value.takeIf { it != last.resolved } }
                    if (found != null) emit(keep(request.toReady(found)))
                }

            private fun ResolutionRequest.answers(
                last: LoadedDashboard.Ready?,
                isRefresh: Boolean = false,
            ) = viewer.resolutions(
                profile = profile,
                dashboard = dashboard,
                selection = selection,
                window = window,
                earlier =
                    last?.run {
                        EarlierResolution(
                            resolved = resolved,
                            selection = selection,
                            window = window,
                            isRefresh = isRefresh,
                        )
                    },
            )

            // A panel can start before the variables that it does not use are there. The dashboard of an earlier
            // opening has all of its panels and answers, so it stays until the new one is complete.
            private fun resolve(
                request: ResolutionRequest,
                earlier: LoadedDashboard.Ready?,
            ): Flow<LoadedDashboard> =
                flow {
                    var last: Outcome<ResolvedDashboard>? = null
                    val hasSteps = kept.let { it == null || it.opening == dashboard.opening }
                    request.answers(earlier).collect { answer ->
                        last = answer
                        if (hasSteps && answer is Outcome.Success) {
                            emit(request.toReady(answer.value).copy(isLoading = true))
                        }
                    }
                    last?.let { emit(request.finish(it)) }
                }

            private fun ResolutionRequest.finish(answer: Outcome<ResolvedDashboard>): LoadedDashboard =
                when (answer) {
                    is Outcome.Success -> {
                        keep(toReady(answer.value))
                    }

                    is Outcome.Failure -> {
                        this@ProfileLoad.dashboard.isOutdated = true
                        failed(answer.error)
                    }
                }

            private fun ResolutionRequest.toReady(answer: ResolvedDashboard) =
                LoadedDashboard.Ready(
                    profile = profile,
                    resolved = answer,
                    window = window,
                    selection = selection,
                    opening = this@ProfileLoad.dashboard.opening,
                )

            private fun failed(error: StackError): LoadedDashboard {
                if (error.isRefusal) {
                    dashboard.loaded = null
                    dashboard.shown = null
                }
                return kept?.copy(problem = error, isLoading = false) ?: LoadedDashboard.Failed(error)
            }

            private fun keep(ready: LoadedDashboard.Ready): LoadedDashboard = ready.also { dashboard.loaded = it }

            private fun LoadedDashboard.Ready.answers(request: ResolutionRequest): Boolean =
                canContinue(request, dashboard.opening) && window == request.window && selection == request.selection
        }
    }

// A period such as `now/d` starts at another time in another zone, so no earlier answer counts.
internal fun LoadedDashboard.Ready.canContinue(
    request: ResolutionRequest,
    current: Int,
): Boolean = opening == current && resolved.dashboard.timeZone == request.dashboard.timeZone

private fun ticks(interval: Duration?): Flow<Unit> =
    flow {
        while (interval?.isPositive() == true) {
            delay(interval)
            emit(Unit)
        }
    }

internal fun DashboardSnapshot.toReady(
    profile: Profile,
    opening: Int,
) = LoadedDashboard.Ready(
    profile = profile,
    resolved = resolved,
    window = window,
    selection = VariableSelection(),
    opening = opening,
    snapshot = this,
)
