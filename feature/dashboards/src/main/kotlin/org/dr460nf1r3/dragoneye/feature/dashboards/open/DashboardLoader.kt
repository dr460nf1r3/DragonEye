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
import kotlinx.coroutines.flow.transformLatest
import org.dr460nf1r3.dragoneye.core.dashboard.DashboardViewer
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot
import org.dr460nf1r3.dragoneye.core.dashboard.model.EarlierResolution
import org.dr460nf1r3.dragoneye.core.dashboard.model.OpenDashboard.Live
import org.dr460nf1r3.dragoneye.core.dashboard.model.OpenDashboard.Snapshot
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.OwnProfile
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileOwners
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.isRefusal
import javax.inject.Inject

/** Loads a dashboard of the active profile, and its variables again after each choice of the user. */
internal class DashboardLoader
    @Inject
    constructor(
        private val viewer: DashboardViewer,
        private val own: OwnProfile,
        private val owners: ProfileOwners,
    ) {
        /** Asks the server again when [attempts] or the owner of the profile changes. A permitted feed is no change. */
        fun load(
            uid: String,
            dashboard: OpenDashboard,
            attempts: Flow<Int>,
        ): Flow<LoadedDashboard> =
            own.profile.map { it?.copy(feedHosts = emptySet()) }.distinctUntilChanged().flatMapLatest { profile ->
                if (profile == null) {
                    dashboard.forget()
                    flowOf(LoadedDashboard.Failed(StackError.NotFound))
                } else {
                    combine(isSignedIn(profile), attempts, ::Pair).flatMapLatest { (isSignedIn, _) ->
                        dashboard.noteSession(isSignedIn)
                        ProfileLoad(profile, uid, dashboard).states()
                    }
                }
            }

        private fun isSignedIn(profile: Profile): Flow<Boolean> =
            owners.owner(profile).map { it != null }.distinctUntilChanged()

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
                            emitAll(resolved(last.dashboard))
                        }

                        else -> {
                            if (kept == null && last is Snapshot) keep(last.snapshot.ready())
                            emit(kept?.copy(isLoading = true) ?: LoadedDashboard.Loading)
                        }
                    }
                }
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
                            emit(resolve(request, last?.takeIf { it.opening == dashboard.opening }))
                        }
                    }

            private suspend fun Request.answer(last: LoadedDashboard.Ready?) =
                viewer.resolve(
                    profile = profile,
                    dashboard = dashboard,
                    selection = selection,
                    window = window,
                    earlier = last?.run { EarlierResolution(resolved, selection, window) },
                )

            private suspend fun resolve(
                request: Request,
                last: LoadedDashboard.Ready?,
            ): LoadedDashboard =
                when (val outcome = request.answer(last)) {
                    is Outcome.Failure -> {
                        dashboard.isOutdated = true
                        failed(outcome.error)
                    }

                    is Outcome.Success -> {
                        keep(
                            LoadedDashboard.Ready(
                                profile = profile,
                                resolved = outcome.value,
                                window = request.window,
                                selection = request.selection,
                                opening = dashboard.opening,
                            ),
                        )
                    }
                }

            private fun failed(error: StackError): LoadedDashboard {
                if (error.isRefusal) dashboard.loaded = null
                return kept?.copy(problem = error, isLoading = false) ?: LoadedDashboard.Failed(error)
            }

            private fun keep(ready: LoadedDashboard.Ready): LoadedDashboard = ready.also { dashboard.loaded = it }

            private fun LoadedDashboard.Ready.answers(request: Request): Boolean =
                opening == dashboard.opening && window == request.window && selection == request.selection

            private fun DashboardSnapshot.ready() =
                LoadedDashboard.Ready(
                    profile = profile,
                    resolved = resolved,
                    window = window,
                    selection = VariableSelection(),
                    opening = dashboard.opening,
                    snapshot = this,
                )
        }

        private data class Request(
            val dashboard: Dashboard,
            val window: TimeWindow,
            val selection: VariableSelection,
        )
    }
