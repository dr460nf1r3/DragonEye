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
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.dashboard.DashboardViewer
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot
import org.dr460nf1r3.dragoneye.core.dashboard.model.EarlierResolution
import org.dr460nf1r3.dragoneye.core.dashboard.model.OpenDashboard.Live
import org.dr460nf1r3.dragoneye.core.dashboard.model.OpenDashboard.Snapshot
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.model.StackError
import javax.inject.Inject
import kotlin.time.Duration

/** Loads a dashboard of the active profile, and its variables again after each choice of the user. */
internal class DashboardLoader
    @Inject
    constructor(
        private val viewer: DashboardViewer,
        private val profiles: ProfileStore,
        private val sessions: Sessions,
        private val choices: KeptChoices,
    ) {
        /** Asks the server again when an attempt of [asks] or the session changes. */
        fun load(
            uid: String,
            dashboard: OpenDashboard,
            asks: LoadRequests,
        ): Flow<LoadedDashboard> =
            profiles.active.distinctUntilChanged().flatMapLatest { profile ->
                if (profile == null) {
                    flowOf(LoadedDashboard.Failed(StackError.NotFound))
                } else {
                    combine(isSignedIn(profile), asks.attempts, ::Pair).flatMapLatest { (isSignedIn, _) ->
                        dashboard.noteSession(isSignedIn)
                        ProfileLoad(profile = profile, uid = uid, dashboard = dashboard, refreshes = asks.refreshes)
                            .states()
                            .onEach { state -> if (state is LoadedDashboard.Ready) dashboard.shown = state }
                    }
                }
            }

        private fun isSignedIn(profile: Profile): Flow<Boolean> =
            sessions.state(profile.id).map { it is SessionState.SignedIn }.distinctUntilChanged()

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
                emit(kept?.copy(isLoading = true) ?: LoadedDashboard.Loading)
                when (val opened = viewer.open(profile, uid)) {
                    is Outcome.Failure -> {
                        emit(failed(opened.error))
                    }

                    is Outcome.Success -> {
                        dashboard.opening += 1
                        when (val value = opened.value) {
                            is Live -> {
                                dashboard.isOutdated = false
                                val given = dashboard.choices.value.selection
                                val selection = choices.startOf(profile.id, value.dashboard, given)
                                dashboard.change { it.copy(selection = selection) }
                                emitAll(resolved(value.dashboard))
                            }

                            is Snapshot -> {
                                emit(keep(value.snapshot.toReady(profile, dashboard.opening)))
                            }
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
                            emitAll(resolve(request, last?.takeIf { ready -> ready.opening == dashboard.opening }))
                        }
                        if (source.hasTimeVariables) emitAll(refreshed(request))
                    }

            // The panels have their own refresh. They only start again if a variable has something new, and they show
            // the error of an outage.
            private fun refreshed(request: Request): Flow<LoadedDashboard> =
                merge(refreshes.drop(1), ticks(request.refresh)).transform {
                    val last = kept?.takeIf { ready -> ready.snapshot == null && ready.answers(request) }
                    val answer = last?.let { ready -> request.answers(ready, isRefresh = true).last() }
                    val found = (answer as? Outcome.Success)?.run { value.takeIf { it != last.resolved } }
                    if (found != null) emit(keep(request.toReady(found)))
                }

            private fun Request.answers(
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

            // A panel can start before the variables that it does not use are there.
            private fun resolve(
                request: Request,
                earlier: LoadedDashboard.Ready?,
            ): Flow<LoadedDashboard> =
                flow {
                    var last: Outcome<ResolvedDashboard>? = null
                    request.answers(earlier).collect { answer ->
                        last = answer
                        if (answer is Outcome.Success) emit(request.toReady(answer.value).copy(isLoading = true))
                    }
                    last?.let { emit(request.finish(it)) }
                }

            private fun Request.finish(answer: Outcome<ResolvedDashboard>): LoadedDashboard =
                when (answer) {
                    is Outcome.Success -> {
                        keep(toReady(answer.value))
                    }

                    is Outcome.Failure -> {
                        this@ProfileLoad.dashboard.isOutdated = true
                        failed(answer.error)
                    }
                }

            private fun Request.toReady(answer: ResolvedDashboard) =
                LoadedDashboard.Ready(
                    profile = profile,
                    resolved = answer,
                    window = window,
                    selection = selection,
                    opening = this@ProfileLoad.dashboard.opening,
                )

            private fun failed(error: StackError): LoadedDashboard =
                kept?.copy(problem = error, isLoading = false) ?: LoadedDashboard.Failed(error)

            private fun keep(ready: LoadedDashboard.Ready): LoadedDashboard = ready.also { dashboard.loaded = it }

            private fun LoadedDashboard.Ready.answers(request: Request): Boolean =
                opening == dashboard.opening && window == request.window && selection == request.selection
        }

        private data class Request(
            val dashboard: Dashboard,
            val window: TimeWindow,
            val selection: VariableSelection,
            val refresh: Duration?,
        )

        private fun DashboardChoices.requestFor(source: Dashboard) =
            Request(
                dashboard = source,
                window = window ?: source.window,
                selection = selection,
                refresh = refresh.intervalFor(source),
            )
    }

private val Dashboard.hasTimeVariables: Boolean
    get() = (variables + rows.flatMap { it.variables }).any { it is Variable.Query && it.hasTimeRefresh }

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
    window = resolved.dashboard.window,
    selection = VariableSelection(),
    opening = opening,
    snapshot = this,
)
