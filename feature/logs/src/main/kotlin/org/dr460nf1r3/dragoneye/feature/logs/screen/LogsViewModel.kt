package org.dr460nf1r3.dragoneye.feature.logs.screen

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
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.logs.LogSettings
import org.dr460nf1r3.dragoneye.core.logs.logql.LineFilterRequest
import org.dr460nf1r3.dragoneye.core.logs.logql.QueryResult
import org.dr460nf1r3.dragoneye.core.logs.logql.appliedTo
import org.dr460nf1r3.dragoneye.core.logs.logql.resultOf
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.OwnProfile
import org.dr460nf1r3.dragoneye.core.query.log.withLogRun
import org.dr460nf1r3.dragoneye.core.query.log.withSavedLogs
import org.dr460nf1r3.dragoneye.core.queryview.KeptQueries
import org.dr460nf1r3.dragoneye.core.ui.feed.KEEP_FOR_ROTATION
import org.dr460nf1r3.dragoneye.feature.logs.editor.LabelSearch
import org.dr460nf1r3.dragoneye.feature.logs.editor.LogDraft
import org.dr460nf1r3.dragoneye.feature.logs.editor.LogDrafts
import org.dr460nf1r3.dragoneye.feature.logs.editor.isRunnable
import org.dr460nf1r3.dragoneye.feature.logs.editor.replaced
import org.dr460nf1r3.dragoneye.feature.logs.navigation.LogSearch
import org.dr460nf1r3.dragoneye.feature.logs.navigation.LogsKey
import org.dr460nf1r3.dragoneye.feature.logs.navigation.RelatedSearch
import org.dr460nf1r3.dragoneye.feature.logs.read.LinkedLabels
import org.dr460nf1r3.dragoneye.feature.logs.read.LiveControl
import org.dr460nf1r3.dragoneye.feature.logs.read.LogReader

@HiltViewModel(assistedFactory = LogsViewModel.Factory::class)
internal class LogsViewModel
    @AssistedInject
    constructor(
        @Assisted key: LogsKey,
        saved: SavedStateHandle,
        own: OwnProfile,
        private val kept: KeptQueries,
        private val reader: LogReader,
        private val labels: LabelSearch,
    ) : ViewModel() {
        val drafts = LogDrafts(saved, first = LogDraft.forLink(key.link))
        private val session = MutableStateFlow<LogSession?>(null)
        private val linkedSource = (key.link as? LogSearch)?.source

        /** The query of the editor with the data source of the link. */
        val search: LogSearch get() = drafts.current.run { LogSearch(expression, window, linkedSource) }
        val linked = LinkedLabels(link = key.link as? RelatedSearch, drafts = drafts, labels = labels)
        val live =
            LiveControl(drafts, reader) { query, isRepeated -> run(query, isRepeated = isRepeated, isLive = true) }
        private val states =
            LogStates(drafts = drafts, reader = reader, labels = labels, kept = kept, linked = linked)

        val state: StateFlow<LogsState> =
            session.flatMapLatest(states::statesOf).stateIn(
                scope = viewModelScope,
                started = KEEP_FOR_ROTATION,
                initialValue = LogsState.Loading,
            )

        init {
            viewModelScope.launch {
                val repeated = drafts.lastRun
                val search = key.link as? LogSearch
                var first = repeated ?: search?.let { drafts.current }
                own.profile.collect { profile ->
                    reader.forget()
                    val source = linkedSource ?: profile?.lokiUid
                    session.value = LogSession(profile, source)
                    if (profile != null && source != null) {
                        solveLink()
                        first?.let { run(it, isRepeated = repeated != null) }
                        first = null
                    }
                }
            }
        }

        /** Asks Loki which labels of the link it has. */
        fun solveLink() {
            val place = session.value?.placeFor(reader.rangeOf(drafts.current.window)) ?: return
            linked.solve(scope = viewModelScope, place = place, onQuery = { run() })
        }

        /**
         * A text that never ran can be half of a query, so another period does not run it. The history has no
         * period, so it does not get the query again.
         */
        fun show(window: TimeWindow) {
            if (window == drafts.current.window) return
            drafts.write(drafts.current.copy(window = window))
            if (drafts.lastRun?.expression == drafts.current.expression) run(isRepeated = true)
        }

        /** Changes the query of the visible lines, and runs it if Loki can. */
        fun filter(request: LineFilterRequest) {
            val shown = reader.result.value.answer ?: return
            val changed = request.appliedTo(shown.query.expression) ?: return
            drafts.write(drafts.current.replaced(changed))
            run()
        }

        /**
         * A repeated run is one that the user did not start, so it is not in the history. A live tail continues with
         * the next query.
         */
        fun run(
            query: LogDraft = drafts.current,
            isRepeated: Boolean = false,
            isLive: Boolean = live.continuesWith(query),
        ) {
            val (profile, source) = session.value ?: return
            if (profile == null || source == null || !query.isRunnable()) return
            if (resultOf(query.expression) == QueryResult.NUMBERS) {
                stop()
                reader.refuse(query.expression)
            } else {
                drafts.lastRun = query
                if (!isRepeated) viewModelScope.launch { kept.addRun(profile.id) { withLogRun(query.expression, it) } }
                reader.run(scope = viewModelScope, profile = profile, source = source, draft = query, isLive = isLive)
            }
        }

        /** Loads the newest lines of the visible query, also if the user already writes another one. */
        fun refresh() {
            drafts.lastRun?.let { run(it, isRepeated = true) }
        }

        fun loadOlder() {
            reader.loadOlder(viewModelScope)
        }

        fun stop() {
            reader.stop()
            val shown = reader.result.value.answer
            drafts.lastRun = shown?.let { drafts.lastRun?.replaced(it.query.expression) }
        }

        /** The names of the labels, or the values if there is a [label], next to the [others] of the selector. */
        fun askLabels(
            label: String?,
            others: List<LabelMatcher>,
        ) {
            val place = session.value?.placeFor(reader.rangeOf(drafts.current.window)) ?: return
            labels.ask(scope = viewModelScope, place = place, label = label, others = others)
        }

        fun change(change: (LogSettings) -> LogSettings) {
            viewModelScope.launch {
                val written = reader.change(change)
                if (written is Outcome.Failure) kept.tell(written.error)
            }
        }

        fun save(name: String) {
            val profile = session.value?.profile ?: return
            val expression = drafts.current.expression
            viewModelScope.launch { kept.save(profile.id, name) { withSavedLogs(it, expression) } }
        }

        fun forgetNotice() {
            kept.forget()
        }

        @AssistedFactory
        fun interface Factory {
            fun create(key: LogsKey): LogsViewModel
        }
    }
