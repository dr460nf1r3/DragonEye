package org.dr460nf1r3.dragoneye.feature.dashboards.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.ui.feed.KEEP_FOR_ROTATION
import org.dr460nf1r3.dragoneye.feature.dashboards.open.RefusedStar
import org.dr460nf1r3.dragoneye.feature.dashboards.open.StarredDashboards
import javax.inject.Inject

@HiltViewModel
internal class DashboardListViewModel
    @Inject
    constructor(
        private val profiles: ProfileStore,
        private val sessions: Sessions,
        private val feed: DashboardListFeed,
        private val stars: StarredDashboards,
    ) : ViewModel() {
        private val attempts = MutableStateFlow(0)
        private val filter = MutableStateFlow("")
        private val refusedStar = MutableStateFlow<RefusedStar?>(null)

        val state: StateFlow<DashboardListState> =
            combine(
                flow = readingsOfActiveProfile(),
                flow2 = filter,
                flow3 = refusedStar,
                flow4 = changedStars(),
            ) { reading, text, refused, changes ->
                reading?.toState(text, refused, changes) ?: DashboardListState.NoProfile
            }.stateIn(
                scope = viewModelScope,
                started = KEEP_FOR_ROTATION,
                initialValue = DashboardListState.Loading,
            )

        fun search(text: String) {
            filter.value = text
        }

        fun refresh() {
            refusedStar.value = null
            attempts.update { it + 1 }
        }

        fun setStarred(
            uid: String,
            isStarred: Boolean,
        ) {
            viewModelScope.launch {
                val error = profiles.active.first()?.let { stars.set(it, uid, isStarred) }
                refusedStar.value = error?.let { RefusedStar(uid, isStarred, it) }
            }
        }

        private fun changedStars(): Flow<Map<String, Boolean>> =
            profiles.active.flatMapLatest { profile -> profile?.let { stars.changes(it.id) } ?: flowOf(emptyMap()) }

        private fun readingsOfActiveProfile(): Flow<DashboardListReading?> =
            profiles.active.distinctUntilChanged().flatMapLatest { profile ->
                if (profile == null) {
                    flowOf(null)
                } else {
                    val session = sessions.state(profile.id).map { it is SessionState.SignedIn }.distinctUntilChanged()
                    combine(session, attempts, ::Pair)
                        .flatMapLatest { feed.readings(profile) }
                        .onEach { if (it.isFromServer) stars.forget(profile.id) }
                }
            }
    }
