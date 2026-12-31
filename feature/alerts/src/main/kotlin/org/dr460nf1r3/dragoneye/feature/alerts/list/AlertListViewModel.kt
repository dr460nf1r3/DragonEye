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
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.alerts.AlertFilter
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.ui.feed.KEEP_FOR_ROTATION
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionEvent
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionNotice
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionState
import org.dr460nf1r3.dragoneye.feature.alerts.action.AlertControl
import org.dr460nf1r3.dragoneye.feature.alerts.feed.ListFeed
import org.dr460nf1r3.dragoneye.feature.alerts.rowKey

private const val CHOICE = "choice"
private const val SELECTION = "selection"

private val NOTHING = emptySet<String>()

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

        private val selection = saved.getMutableStateFlow(key = SELECTION, initialValue = Json.encodeToString(NOTHING))

        val state: StateFlow<AlertListState> =
            combine(
                feed.states(onlyActive = matchers.isNotEmpty()),
                choice.map { Json.decodeFromString<ListChoice>(it) },
                ListFeed.State::toListState,
            ).onEach { list ->
                if (list is AlertListState.Content) changeSelection { it.keptIn(list) }
            }.combine(selection.map { Json.decodeFromString<Set<String>>(it) }) { list, rows ->
                if (list is AlertListState.Content) list.copy(selection = rows intersect list.rowKeys) else list
            }.stateIn(
                scope = viewModelScope,
                started = KEEP_FOR_ROTATION,
                initialValue = AlertListState.Loading,
            )

        val actions: StateFlow<ActionState> = control.state

        init {
            // The alerts without a silence stay selected, so the user can try again.
            viewModelScope.launch {
                control.state
                    .distinctUntilChangedBy { it.count }
                    .collect { (it.notice as? ActionNotice.DoneEach)?.let(::keepFailed) }
            }
        }

        fun choose(choice: ListChoice) {
            this.choice.value = Json.encodeToString(choice)
        }

        /** Selects exactly these [rows]. */
        fun select(rows: Set<String>) = changeSelection { rows }

        fun refresh() {
            feed.refresh()
        }

        fun handle(event: ActionEvent) {
            viewModelScope.launch { control.handle(event, feed) }
        }

        private fun keepFailed(notice: ActionNotice.DoneEach) {
            val failed = notice.failed.mapTo(mutableSetOf()) { it.profile.id.rowKey(it.alert.fingerprint) }
            changeSelection { it intersect failed }
        }

        private fun changeSelection(change: (Set<String>) -> Set<String>) =
            selection.update { Json.encodeToString(change(Json.decodeFromString<Set<String>>(it))) }

        @AssistedFactory
        interface Factory {
            fun create(matchers: List<LabelMatcher>): AlertListViewModel
        }
    }
