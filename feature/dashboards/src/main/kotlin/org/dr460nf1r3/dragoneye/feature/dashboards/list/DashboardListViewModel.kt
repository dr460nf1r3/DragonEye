package org.dr460nf1r3.dragoneye.feature.dashboards.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.model.OwnProfile
import org.dr460nf1r3.dragoneye.core.model.current
import org.dr460nf1r3.dragoneye.core.ui.feed.KEEP_FOR_ROTATION
import org.dr460nf1r3.dragoneye.feature.dashboards.open.RecentDashboards
import org.dr460nf1r3.dragoneye.feature.dashboards.open.RefusedStar
import org.dr460nf1r3.dragoneye.feature.dashboards.open.StarredDashboards
import javax.inject.Inject

@HiltViewModel
internal class DashboardListViewModel
    @Inject
    constructor(
        private val own: OwnProfile,
        private val feed: DashboardListFeed,
        private val stars: StarredDashboards,
        private val recent: RecentDashboards,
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
                flow5 = own.profile.flatMapLatest { profile -> profile?.let(recent::ofProfile) ?: flowOf(emptyList()) },
            ) { reading, text, refused, changes, recent ->
                reading?.toState(text = text, refusedStar = refused, stars = changes, recent = recent)
                    ?: DashboardListState.NoProfile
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
                val error = own.current()?.let { stars.set(it, uid, isStarred) }
                refusedStar.value = error?.let { RefusedStar(uid, isStarred, it) }
            }
        }

        fun clearRecent() {
            viewModelScope.launch { own.current()?.let { recent.clear(it) } }
        }

        private fun changedStars(): Flow<Map<String, Boolean>> =
            own.profile.flatMapLatest { profile -> profile?.let { stars.changes(it) } ?: flowOf(emptyMap()) }

        private fun readingsOfActiveProfile(): Flow<DashboardListReading?> =
            own.profile.flatMapLatest { profile ->
                if (profile == null) {
                    flowOf(null)
                } else {
                    attempts
                        .flatMapLatest { feed.readings(profile) }
                        .onEach { if (it.isFromServer) stars.forget(profile) }
                }
            }
    }
