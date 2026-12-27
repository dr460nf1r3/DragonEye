package org.dr460nf1r3.dragoneye.feature.alerts.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionEvent
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionState
import org.dr460nf1r3.dragoneye.feature.alerts.action.AlertControl
import org.dr460nf1r3.dragoneye.feature.alerts.feed.AlertFeed
import org.dr460nf1r3.dragoneye.feature.alerts.feed.KEEP_FOR_ROTATION_MILLIS

@HiltViewModel(assistedFactory = AlertDetailViewModel.Factory::class)
internal class AlertDetailViewModel
    @AssistedInject
    constructor(
        @Assisted fingerprint: String,
        private val profiles: ProfileStore,
        private val earlier: EarlierOccurrences,
        private val feed: AlertFeed,
        private val control: AlertControl,
    ) : ViewModel() {
        private val key = Fingerprint(fingerprint)

        val state: StateFlow<AlertDetailState> =
            combine(feed.states(), occurrences()) { state, occurrences -> state.toDetailState(key, occurrences) }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(KEEP_FOR_ROTATION_MILLIS),
                    initialValue = AlertDetailState.Loading,
                )

        val actions: StateFlow<ActionState> = control.state

        fun refresh() {
            feed.refresh()
        }

        fun handle(event: ActionEvent) {
            viewModelScope.launch { control.handle(event, feed) }
        }

        private fun occurrences(): Flow<Occurrences> =
            combine(profiles.active.distinctUntilChanged(), feed.refreshes, ::Pair).transformLatest { (profile, _) ->
                if (profile?.relayUrl == null) {
                    emit(Occurrences.Unavailable)
                } else {
                    emit(Occurrences.Loading)
                    emit(earlier.find(profile, key))
                }
            }

        @AssistedFactory
        interface Factory {
            fun create(fingerprint: String): AlertDetailViewModel
        }
    }
