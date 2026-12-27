package org.dr460nf1r3.dragoneye.feature.dashboards.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.dashboard.DashboardCatalog
import org.dr460nf1r3.dragoneye.core.dashboard.isOutage
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.dashboards.open.StarredDashboards
import javax.inject.Inject

private const val KEEP_FOR_ROTATION_MILLIS = 5_000L

@HiltViewModel
internal class DashboardListViewModel
    @Inject
    constructor(
        private val profiles: ProfileStore,
        private val sessions: Sessions,
        private val catalog: DashboardCatalog,
        private val kept: KeptDashboards,
        private val stars: StarredDashboards,
    ) : ViewModel() {
        private val attempts = MutableStateFlow(0)
        private val filter = MutableStateFlow("")
        private val starProblem = MutableStateFlow<StackError?>(null)

        // A screen that comes back shows this until the server gives a new list.
        private var last: Listing = Listing.Loading

        val state: StateFlow<DashboardListState> =
            combine(flow = listings(), flow2 = filter, flow3 = starProblem, flow4 = changedStars()) {
                listing,
                text,
                problem,
                changes,
                ->
                listing.toState(text, problem, changes)
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(KEEP_FOR_ROTATION_MILLIS),
                initialValue = DashboardListState.Loading,
            )

        fun search(text: String) {
            filter.value = text
        }

        fun refresh() {
            starProblem.value = null
            attempts.update { it + 1 }
        }

        fun setStarred(
            uid: String,
            isStarred: Boolean,
        ) {
            viewModelScope.launch {
                profiles.active.first()?.let { starProblem.value = stars.set(it, uid, isStarred) }
            }
        }

        private fun changedStars(): Flow<Map<String, Boolean>> =
            profiles.active.flatMapLatest { profile -> profile?.let { stars.changes(it.id) } ?: flowOf(emptyMap()) }

        private fun listings(): Flow<Listing> =
            profiles.active.distinctUntilChanged().flatMapLatest { profile ->
                if (profile == null) {
                    flowOf(Listing.NoProfile)
                } else {
                    val session = sessions.state(profile.id).map { it is SessionState.SignedIn }.distinctUntilChanged()
                    combine(session, attempts, ::Pair).flatMapLatest { listing(profile) }
                }
            }

        private fun listing(profile: Profile): Flow<Listing> =
            flow {
                val before = last.takeIf { it.profile == profile } ?: Listing.Loading
                emit(before.refreshing())
                val listing =
                    when (val answer = catalog.search(profile, text = "")) {
                        is Outcome.Failure -> failed(profile, answer.error, before)
                        is Outcome.Success -> found(profile, answer.value)
                    }
                last = listing
                emit(listing)
                if (listing is Listing.Found &&
                    listing.problem == null
                ) {
                    kept.retainStarred(profile.id, listing.dashboards)
                }
            }

        private fun found(
            profile: Profile,
            dashboards: List<DashboardSummary>,
        ): Listing {
            stars.forget(profile.id)
            return Listing.Found(profile, dashboards)
        }

        private suspend fun failed(
            profile: Profile,
            error: StackError,
            before: Listing,
        ): Listing {
            val saved = if (error.isOutage) kept.list(profile.id) else emptyList()
            return when {
                saved.isNotEmpty() -> Listing.Kept(profile, error, saved)
                before is Listing.Found && error != StackError.SignedOut -> before.copy(problem = error)
                else -> Listing.Failed(error)
            }
        }
    }
