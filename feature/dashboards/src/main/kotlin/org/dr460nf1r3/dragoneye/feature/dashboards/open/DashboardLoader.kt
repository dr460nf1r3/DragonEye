package org.dr460nf1r3.dragoneye.feature.dashboards.open

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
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
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.model.StackError
import javax.inject.Inject

/** Loads a dashboard of the active profile, and its variables again after each choice of the user. */
internal class DashboardLoader
    @Inject
    constructor(
        private val viewer: DashboardViewer,
        private val profiles: ProfileStore,
        private val sessions: Sessions,
        private val choices: KeptChoices,
    ) {
        /** Asks the server again when [attempts] or the session changes. */
        fun load(
            uid: String,
            dashboard: OpenDashboard,
            attempts: Flow<Int>,
        ): Flow<LoadedDashboard> =
            profiles.active.distinctUntilChanged().flatMapLatest { profile ->
                if (profile == null) {
                    flowOf(LoadedDashboard.Failed(StackError.NotFound))
                } else {
                    combine(isSignedIn(profile), attempts, ::Pair).flatMapLatest { (isSignedIn, _) ->
                        dashboard.noteSession(isSignedIn)
                        ProfileLoad(profile, uid, dashboard).states().onEach { state ->
                            if (state is LoadedDashboard.Ready) dashboard.shown = state
                        }
                    }
                }
            }

        private fun isSignedIn(profile: Profile): Flow<Boolean> =
            sessions.state(profile.id).map { it is SessionState.SignedIn }.distinctUntilChanged()

        private inner class ProfileLoad(
            private val profile: Profile,
            private val uid: String,
            private val dashboard: OpenDashboard,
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
                                start(value.dashboard)
                                emitAll(resolved(value.dashboard))
                            }

                            is Snapshot -> {
                                emit(keep(value.snapshot.toReady(profile, dashboard.opening)))
                            }
                        }
                    }
                }
            }

            private suspend fun start(source: Dashboard) {
                val given = dashboard.choices.value.selection
                val selection = choices.startOf(profile.id, source, given)
                dashboard.change { it.copy(selection = selection) }
            }

            private fun resolved(source: Dashboard): Flow<LoadedDashboard> =
                dashboard.choices
                    .map { Request(source, it.window ?: source.window, it.selection) }
                    .distinctUntilChanged()
                    .transformLatest { request ->
                        val last = kept?.takeIf { it.snapshot == null }
                        if (last != null && last.answers(request)) {
                            emit(last)
                        } else {
                            emit(kept?.copy(isLoading = true) ?: LoadedDashboard.Loading)
                            emitAll(resolve(request, last?.takeIf { it.opening == dashboard.opening }))
                        }
                    }

            private fun Request.answers(last: LoadedDashboard.Ready?) =
                viewer.resolutions(
                    profile = profile,
                    dashboard = dashboard,
                    selection = selection,
                    window = window,
                    earlier = last?.run { EarlierResolution(resolved, selection, window) },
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
        )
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
