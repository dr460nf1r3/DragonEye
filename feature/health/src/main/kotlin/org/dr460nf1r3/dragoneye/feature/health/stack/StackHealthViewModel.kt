package org.dr460nf1r3.dragoneye.feature.health.stack

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import org.dr460nf1r3.dragoneye.core.health.StackHealthSource
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.feature.health.stack.StackHealthState.Loaded
import java.time.Clock
import javax.inject.Inject

private const val KEEP_FOR_ROTATION_MILLIS = 5_000L

/** Reads the stack each time that the user comes to the screen, because an old state helps nobody. */
@HiltViewModel
internal class StackHealthViewModel
    @Inject
    constructor(
        profiles: ProfileStore,
        private val source: StackHealthSource,
        private val clock: Clock,
    ) : ViewModel() {
        private val refreshes = MutableStateFlow(0)
        private var last: Pair<Profile, Loaded>? = null

        val state: StateFlow<StackHealthState> =
            profiles.active
                .distinctUntilChanged()
                .flatMapLatest { if (it == null) flowOf(StackHealthState.NoProfile) else healthOf(it) }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(KEEP_FOR_ROTATION_MILLIS),
                    initialValue = StackHealthState.Loading,
                )

        fun refresh() {
            refreshes.update { it + 1 }
        }

        private fun healthOf(profile: Profile): Flow<StackHealthState> =
            refreshes.flatMapLatest {
                flow {
                    val before = last?.takeIf { (owner, _) -> owner == profile }?.second
                    emit(before?.copy(isRefreshing = true) ?: StackHealthState.Loading)
                    val health = source.read(profile)
                    val loaded = Loaded(profile.name, health, readAt = clock.instant())
                    last = profile to loaded
                    emit(loaded)
                }
            }
    }
