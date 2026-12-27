package org.dr460nf1r3.dragoneye.feature.query.console

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.query.completion.Completion
import org.dr460nf1r3.dragoneye.core.query.completion.CompletionList
import org.dr460nf1r3.dragoneye.core.query.completion.insert
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.log.QueryLogStore
import org.dr460nf1r3.dragoneye.core.query.log.withSaved
import org.dr460nf1r3.dragoneye.feature.query.navigation.ConsoleKey

private const val KEEP_FOR_ROTATION_MILLIS = 5_000L

@HiltViewModel(assistedFactory = ConsoleViewModel.Factory::class)
internal class ConsoleViewModel
    @AssistedInject
    constructor(
        @Assisted key: ConsoleKey,
        saved: SavedStateHandle,
        profiles: ProfileStore,
        private val logs: QueryLogStore,
        private val runs: QueryRuns,
        private val search: SuggestionSearch,
    ) : ViewModel() {
        private val draft = QueryDraft(saved, key.query)
        private val session = MutableStateFlow<Session?>(null)
        private val profile: Profile? get() = session.value?.profile

        /** The text for a new editor. The editor has its own state after that. */
        val expression: String get() = draft.expression

        val state: StateFlow<ConsoleState> =
            session.flatMapLatest(::statesOf).stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(KEEP_FOR_ROTATION_MILLIS),
                initialValue = ConsoleState.Loading,
            )

        init {
            viewModelScope.launch {
                val repeated = draft.lastRun
                var first = repeated ?: key.query
                profiles.active.distinctUntilChanged().collect { profile ->
                    search.close()
                    runs.forget()
                    session.value = Session(profile)
                    if (profile != null) {
                        first?.let { run(it, isRepeated = repeated != null) }
                        first = null
                    }
                }
            }
        }

        /** The user changed the text or moved the [cursor]. */
        fun edit(
            text: String,
            cursor: Int,
        ) {
            val before = draft.expression
            if (text != before) {
                draft.write(text, cursor)
                search.narrow(before = before, after = text, cursor = cursor)
                suggest(isManual = false)
            } else if (cursor != draft.cursor) {
                draft.cursor = cursor
                search.close()
            }
        }

        /** With [isManual] the user asked for the list. */
        fun suggest(isManual: Boolean = true) {
            profile?.let { search.ask(scope = viewModelScope, profile = it, draft = draft, isManual = isManual) }
        }

        fun closeSuggestions() {
            search.close()
        }

        /** The text for the editor. Null if the list closed before the tap arrived. */
        fun take(entry: Completion): CompletionList.Edit? {
            val list = search.suggestions.value?.list ?: return null
            val edit = list.insert(entry, draft.expression)
            search.close()
            draft.write(edit.query, edit.cursor)
            if (entry.isOpen) suggest(isManual = false)
            return edit
        }

        /** Runs the query again, but not a text that never ran, because it can be half of a query. */
        fun show(
            mode: ConsoleQuery.Mode = draft.query.value.mode,
            window: TimeWindow = draft.query.value.window,
        ) {
            val changed = draft.query.value.copy(mode = mode, window = window)
            if (changed == draft.query.value) return
            draft.write(changed)
            if (draft.lastRun?.expression == changed.expression) run()
        }

        fun measure(width: Int) {
            runs.measure(width)
        }

        fun run(
            query: ConsoleQuery = draft.query.value,
            isRepeated: Boolean = false,
        ) {
            val profile = profile ?: return
            if (query.expression.isBlank()) return
            search.close()
            draft.lastRun = query
            runs.start(scope = viewModelScope, profile = profile, query = query, isRepeated = isRepeated)
        }

        fun stop() {
            runs.stop()
            draft.lastRun =
                runs.result.value.answer
                    ?.query
        }

        /** Replaces a saved query with the same [name], so the screen asks before. */
        fun save(name: String) {
            val profile = profile ?: return
            val query = draft.query.value
            viewModelScope.launch { logs.update(profile.id) { it.withSaved(name, query) } }
        }

        private fun statesOf(session: Session?): Flow<ConsoleState> =
            when {
                session == null -> flowOf(ConsoleState.Loading)
                session.profile == null -> flowOf(ConsoleState.NoProfile)
                else -> open(session.profile)
            }

        private fun open(profile: Profile): Flow<ConsoleState> =
            combine(
                flow = draft.query,
                flow2 = search.suggestions,
                flow3 = runs.result,
                flow4 = logs.log(profile.id),
            ) { query, suggestions, result, log ->
                ConsoleState.Open(
                    query = query,
                    suggestions = suggestions,
                    result = result,
                    savedNames = log.saved.map { it.name }.toSet(),
                )
            }

        private data class Session(
            val profile: Profile?,
        )

        @AssistedFactory
        fun interface Factory {
            fun create(key: ConsoleKey): ConsoleViewModel
        }
    }
