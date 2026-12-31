package org.dr460nf1r3.dragoneye.feature.query.console

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.model.OwnProfile
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.query.completion.Completion
import org.dr460nf1r3.dragoneye.core.query.completion.CompletionList
import org.dr460nf1r3.dragoneye.core.query.completion.insert
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.console.sourceIn
import org.dr460nf1r3.dragoneye.core.query.log.QueryLanguage
import org.dr460nf1r3.dragoneye.core.query.log.withRun
import org.dr460nf1r3.dragoneye.core.query.log.withSaved
import org.dr460nf1r3.dragoneye.core.query.log.withSavedLogs
import org.dr460nf1r3.dragoneye.core.queryview.KeptQueries
import org.dr460nf1r3.dragoneye.core.ui.feed.KEEP_FOR_ROTATION
import org.dr460nf1r3.dragoneye.feature.query.console.SuggestionSearch.Cause
import org.dr460nf1r3.dragoneye.feature.query.navigation.ConsoleKey

@HiltViewModel(assistedFactory = ConsoleViewModel.Factory::class)
internal class ConsoleViewModel
    @AssistedInject
    constructor(
        @Assisted private val key: ConsoleKey,
        saved: SavedStateHandle,
        own: OwnProfile,
        private val kept: KeptQueries,
        private val runs: QueryRuns,
        private val search: SuggestionSearch,
    ) : ViewModel() {
        private val draft = QueryDraft(saved, key.query)
        private val session = MutableStateFlow<ConsoleSession?>(null)
        private val repeated = draft.lastRun

        // A query that opens the screen, until it runs. It can wait for the choice of a data source.
        private var first = repeated ?: key.query
        private val profile: Profile? get() = session.value?.profile

        private val states = ConsoleStates(draft = draft, runs = runs, search = search, kept = kept)

        /** The text for a new editor. The editor saves its own state after that. */
        val expression: String get() = draft.expression

        val state: StateFlow<ConsoleState> =
            session.flatMapLatest(states::statesOf).stateIn(
                scope = viewModelScope,
                started = KEEP_FOR_ROTATION,
                initialValue = ConsoleState.Loading,
            )

        init {
            viewModelScope.launch {
                own.profile.collect { profile ->
                    search.close()
                    runs.forget()
                    session.value = ConsoleSession(profile)
                    if (profile != null) first?.let { run(it, isRepeated = repeated != null) }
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
                suggest(Cause.TYPING)
            } else if (cursor != draft.cursor) {
                draft.cursor = cursor
                search.close()
            }
        }

        fun suggest(cause: Cause = Cause.BUTTON) {
            profile?.let { search.ask(scope = viewModelScope, profile = it, draft = draft, cause = cause) }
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
            if (entry.isOpen) suggest(Cause.ENTRY)
            return edit
        }

        /** Nothing runs, and the old result stays. The answer is the text for the editor. */
        fun show(language: QueryLanguage): CompletionList.Edit? {
            if (language == draft.query.value.language) return null
            search.close()
            draft.switchTo(language)
            return CompletionList.Edit(draft.expression, draft.cursor)
        }

        /**
         * Runs the query again, but not a text that never ran, because it can be half of a query. The history has the
         * mode of a query but not its period.
         */
        fun show(
            mode: ConsoleQuery.Mode = draft.query.value.mode,
            window: TimeWindow = draft.query.value.window,
        ) {
            val before = draft.query.value
            val changed = before.copy(mode = mode, window = window)
            if (changed == before) return
            draft.write(changed)
            val last = draft.lastRun?.copy(mode = before.mode, window = before.window)
            if (last == before) run(isRepeated = mode == before.mode)
        }

        fun measure(width: Int) {
            runs.measure(width)
        }

        /** The history gets the query unless [isRepeated], which is true if the user did not start this run. */
        fun run(
            query: ConsoleQuery = draft.query.value,
            isRepeated: Boolean = false,
        ) {
            val profile = profile ?: return
            if (query.expression.isBlank() || query.sourceIn(profile) == null) return
            first = null
            search.close()
            if (query.isForLines) {
                stop()
                runs.refuse(query)
            } else {
                draft.lastRun = query
                if (!isRepeated) viewModelScope.launch { kept.addRun(profile.id) { withRun(query, it) } }
                runs.start(scope = viewModelScope, profile = profile, query = query)
            }
        }

        fun stop() {
            runs.stop()
            draft.lastRun =
                runs.result.value.answer
                    ?.query
        }

        fun save(name: String) {
            val profile = profile ?: return
            val query = draft.query.value
            viewModelScope.launch {
                kept.save(profile.id, name, key.prefill?.origin) {
                    if (query.isForLines) withSavedLogs(it, expression = query.expression) else withSaved(it, query)
                }
            }
        }

        fun forgetNotice() {
            kept.forget()
        }

        @AssistedFactory
        fun interface Factory {
            fun create(key: ConsoleKey): ConsoleViewModel
        }
    }
