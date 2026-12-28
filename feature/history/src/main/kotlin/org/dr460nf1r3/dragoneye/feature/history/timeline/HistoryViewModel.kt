package org.dr460nf1r3.dragoneye.feature.history.timeline

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.HistoryQuery
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.kept.awaitOtherThan
import org.dr460nf1r3.dragoneye.core.model.DeviceNetwork
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.isOutage
import org.dr460nf1r3.dragoneye.core.model.isRefusal
import org.dr460nf1r3.dragoneye.core.ui.feed.KEEP_FOR_ROTATION
import org.dr460nf1r3.dragoneye.feature.history.filter.HistoryFilter
import org.dr460nf1r3.dragoneye.feature.history.filter.HistoryPeriod
import org.dr460nf1r3.dragoneye.feature.history.filter.rangeAt
import org.dr460nf1r3.dragoneye.feature.history.navigation.HistoryKey
import java.time.Clock
import java.time.Duration

private const val FILTER = "filter"

// A shorter visit to another app does not take the user back to the first page.
private val KEEP_PAGES = Duration.ofMinutes(5)

@HiltViewModel(assistedFactory = HistoryViewModel.Factory::class)
internal class HistoryViewModel
    @AssistedInject
    constructor(
        @Assisted key: HistoryKey,
        private val saved: SavedStateHandle,
        profiles: ProfileStore,
        private val reader: HistoryReader,
        private val network: DeviceNetwork,
        private val clock: Clock,
    ) : ViewModel() {
        private val alert = key.fingerprint?.let(::Fingerprint)
        private val filter =
            saved.getStateFlow(key = FILTER, initialValue = Json.encodeToString(HistoryFilter())).map {
                Json.decodeFromString<HistoryFilter>(it)
            }
        private val refreshes = MutableStateFlow(0)
        private val wantedPages = Channel<Long>(Channel.CONFLATED)
        private var last: Loaded? = null

        private val histories: Flow<HistoryState> =
            profiles.active.distinctUntilChanged().flatMapLatest { profile ->
                when {
                    profile == null -> flowOf(HistoryState.NoProfile)
                    profile.relayUrl == null -> flowOf(HistoryState.NoRelay)
                    else -> history(profile)
                }
            }

        val state: StateFlow<HistoryState> =
            histories.stateIn(
                scope = viewModelScope,
                started = KEEP_FOR_ROTATION,
                initialValue = HistoryState.Loading,
            )

        fun refresh() {
            refreshes.update { it + 1 }
        }

        /** The [start] is the `next` of the content. */
        fun loadMore(start: Long) {
            wantedPages.trySend(start)
        }

        fun show(period: HistoryPeriod) {
            changeFilter { it.copy(period = period) }
        }

        fun add(matcher: LabelMatcher) {
            changeFilter { it.copy(matchers = (it.matchers + matcher).distinct()) }
        }

        fun remove(matcher: LabelMatcher) {
            changeFilter { it.copy(matchers = it.matchers - matcher) }
        }

        private fun changeFilter(change: (HistoryFilter) -> HistoryFilter) {
            val before = saved.get<String>(FILTER)?.let { Json.decodeFromString<HistoryFilter>(it) } ?: HistoryFilter()
            saved[FILTER] = Json.encodeToString(change(before))
        }

        private fun history(profile: Profile): Flow<HistoryState> =
            combine(filter, refreshes, ::Pair).flatMapLatest { (filter, refresh) ->
                timeline(Question(profile, filter, refresh)).map { HistoryState.Open(filter, it) }
            }

        private fun timeline(question: Question): Flow<Timeline> =
            flow {
                val link = network.link.value
                val before = last?.takeIf { it.question.copy(refresh = question.refresh) == question }
                val isCurrent = before?.answers(question) == true
                val problem = if (isCurrent) null else loadFirst(question, before)
                last?.let { emit(it.content) }
                coroutineScope {
                    if (problem?.isOutage == true) {
                        launch {
                            network.awaitOtherThan(link)
                            refresh()
                        }
                    }
                    wantedPages.receiveAsFlow().collect { start -> loadNext(start) }
                }
            }

        private suspend fun FlowCollector<Timeline>.loadFirst(
            question: Question,
            before: Loaded?,
        ): StackError? {
            emit(before?.run { content.copy(isRefreshing = true) } ?: Timeline.Loading)
            val now = clock.instant()
            val query = HistoryQuery(question.filter.period.rangeAt(now), question.filter.matchers, alert)
            return when (val page = reader.read(question.profile, query)) {
                is Outcome.Success -> {
                    last = Loaded(question, query, Timeline.Content(page.value.entries, now, page.value.next))
                    null
                }

                is Outcome.Failure -> {
                    val shown = before.takeUnless { page.error.isRefusal }
                    last = shown?.run { copy(content = content.copy(problem = page.error)) }
                    if (last == null) emit(Timeline.Failed(page.error))
                    page.error
                }
            }
        }

        private suspend fun FlowCollector<Timeline>.loadNext(start: Long) {
            val loaded = last?.takeIf { it.content.next == start } ?: return
            val content = loaded.content.copy(moreProblem = null)
            emit(content.copy(isLoadingMore = true))
            val answer =
                when (val page = reader.read(loaded.question.profile, loaded.query.copy(before = start))) {
                    is Outcome.Success -> {
                        content.copy(entries = content.entries + page.value.entries, next = page.value.next)
                    }

                    is Outcome.Failure -> {
                        content.copy(moreProblem = page.error)
                    }
                }
            last = loaded.copy(content = answer)
            emit(answer)
        }

        private fun Loaded.answers(question: Question): Boolean =
            this.question == question && clock.instant() < content.loadedAt + KEEP_PAGES && content.problem == null

        private data class Question(
            val profile: Profile,
            val filter: HistoryFilter,
            val refresh: Int,
        )

        /** All pages of one answer have the same range, so an alert that starts between two pages moves nothing. */
        private data class Loaded(
            val question: Question,
            val query: HistoryQuery,
            val content: Timeline.Content,
        )

        @AssistedFactory
        fun interface Factory {
            fun create(key: HistoryKey): HistoryViewModel
        }
    }
