package org.dr460nf1r3.dragoneye.feature.query.console

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.query.completion.CompletionRequest
import org.dr460nf1r3.dragoneye.core.query.completion.LogqlCompletion
import org.dr460nf1r3.dragoneye.core.query.completion.PromqlCompletion
import org.dr460nf1r3.dragoneye.core.query.completion.QueryCompletion
import org.dr460nf1r3.dragoneye.core.query.log.QueryLanguage
import org.dr460nf1r3.dragoneye.core.query.log.QueryLogStore
import org.dr460nf1r3.dragoneye.core.queryview.QueryPeriods
import javax.inject.Inject
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/** One word that is typed at a normal speed is one request to the stack. */
internal val TYPING_PAUSE: Duration = 250.milliseconds

/** The suggestions for the place of the cursor. A new search stops the one before it. */
internal class SuggestionSearch
    @Inject
    constructor(
        private val promql: PromqlCompletion,
        private val logql: LogqlCompletion,
        private val logs: QueryLogStore,
        private val periods: QueryPeriods,
    ) {
        private val current = MutableStateFlow<Suggestions?>(null)
        private var asking: Job? = null
        val suggestions: StateFlow<Suggestions?> = current.asStateFlow()

        fun ask(
            scope: CoroutineScope,
            profile: Profile,
            draft: QueryDraft,
            cause: Cause,
        ) {
            asking?.cancel()
            asking =
                scope.launch {
                    if (cause == Cause.TYPING) delay(TYPING_PAUSE)
                    val query = draft.query.value
                    val completion: QueryCompletion = if (query.language == QueryLanguage.PROMQL) promql else logql
                    val past =
                        logs
                            .log(profile.id)
                            .first()
                            .past
                            .filter { it.language == query.language && it.mode != null }
                    val request =
                        CompletionRequest(
                            query = query.expression,
                            cursor = draft.cursor,
                            range = periods.rangeOf(query.window),
                            history = past.map { it.expression }.distinct(),
                            isManual = cause == Cause.BUTTON,
                            source = query.source,
                        )
                    current.value = Suggestions(completion.complete(profile, request), isManual = cause == Cause.BUTTON)
                }
        }

        /** Keeps what still fits after a change of the text, so the list does not flicker. */
        fun narrow(
            before: String,
            after: String,
            cursor: Int,
        ) {
            current.update { it?.narrowed(before = before, after = after, cursor = cursor) }
        }

        fun close() {
            asking?.cancel()
            current.value = null
        }

        /** Only a typed text waits for a pause. The user expects the other lists at once. */
        enum class Cause { TYPING, ENTRY, BUTTON }
    }
