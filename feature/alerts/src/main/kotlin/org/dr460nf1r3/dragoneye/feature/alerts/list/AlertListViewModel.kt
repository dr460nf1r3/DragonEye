package org.dr460nf1r3.dragoneye.feature.alerts.list

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.alerts.AlertFilter
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.ui.feed.KEEP_FOR_ROTATION
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionEvent
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionState
import org.dr460nf1r3.dragoneye.feature.alerts.action.AlertControl
import org.dr460nf1r3.dragoneye.feature.alerts.feed.ListFeed

private const val CHOICE = "choice"

@HiltViewModel(assistedFactory = AlertListViewModel.Factory::class)
internal class AlertListViewModel
    @AssistedInject
    constructor(
        @Assisted matchers: List<LabelMatcher>,
        saved: SavedStateHandle,
        private val feed: ListFeed,
        private val control: AlertControl,
    ) : ViewModel() {
        // As a text, which is a type that Android can save.
        private val choice =
            saved.getMutableStateFlow(
                key = CHOICE,
                initialValue = Json.encodeToString(ListChoice(filter = AlertFilter(matchers = matchers))),
            )

        val state: StateFlow<AlertListState> =
            combine(
                feed.states(onlyActive = matchers.isNotEmpty()),
                choice.map { Json.decodeFromString<ListChoice>(it) },
                ListFeed.State::toListState,
            ).stateIn(
                scope = viewModelScope,
                started = KEEP_FOR_ROTATION,
                initialValue = AlertListState.Loading,
            )

        val actions: StateFlow<ActionState> = control.state

        fun choose(choice: ListChoice) {
            this.choice.value = Json.encodeToString(choice)
        }

        fun refresh() {
            feed.refresh()
        }

        fun handle(event: ActionEvent) {
            viewModelScope.launch { control.handle(event, feed) }
        }

        @AssistedFactory
        interface Factory {
            fun create(matchers: List<LabelMatcher>): AlertListViewModel
        }
    }
