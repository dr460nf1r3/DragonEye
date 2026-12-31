package org.dr460nf1r3.dragoneye.feature.logs.surrounding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.logs.LogQuery.Direction
import org.dr460nf1r3.dragoneye.core.logs.LogSettingsStore
import org.dr460nf1r3.dragoneye.core.logs.surrounding.SurroundingRuns
import org.dr460nf1r3.dragoneye.core.model.OwnProfile
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.ui.feed.KEEP_FOR_ROTATION
import org.dr460nf1r3.dragoneye.feature.logs.navigation.SurroundingKey
import java.time.Clock
import java.util.UUID

@HiltViewModel(assistedFactory = SurroundingViewModel.Factory::class)
internal class SurroundingViewModel
    @AssistedInject
    constructor(
        @Assisted key: SurroundingKey,
        own: OwnProfile,
        store: LogSettingsStore,
        clock: Clock,
        private val runs: SurroundingRuns,
    ) : ViewModel() {
        private val place = key.place
        private val start =
            SurroundingState(place = place, openedAt = clock.instant(), visit = UUID.randomUUID().toString())
        private var profile: Profile? = null

        val state: StateFlow<SurroundingState> =
            combine(runs.result, store.settings) { result, settings ->
                start.copy(result = result, isWrapped = settings.isWrapped)
            }.stateIn(scope = viewModelScope, started = KEEP_FOR_ROTATION, initialValue = start)

        init {
            viewModelScope.launch {
                own.profile.collect { current ->
                    profile = current
                    if (current == null) runs.forget() else retry()
                }
            }
        }

        fun retry() {
            profile?.let { runs.open(viewModelScope, it, place) }
        }

        fun load(direction: Direction) {
            runs.load(viewModelScope, direction)
        }

        @AssistedFactory
        fun interface Factory {
            fun create(key: SurroundingKey): SurroundingViewModel
        }
    }
