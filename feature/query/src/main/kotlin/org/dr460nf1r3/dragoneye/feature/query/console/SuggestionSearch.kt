package org.dr460nf1r3.dragoneye.feature.query.console

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.query.completion.CompletionRequest
import org.dr460nf1r3.dragoneye.core.query.completion.PromqlCompletion
import org.dr460nf1r3.dragoneye.core.query.log.QueryLogStore
import java.time.Clock
import javax.inject.Inject

/** The suggestions for the place of the cursor. A new search stops the one before it. */
internal class SuggestionSearch
    @Inject
    constructor(
        private val completion: PromqlCompletion,
        private val logs: QueryLogStore,
        private val clock: Clock,
    ) {
        private val current = MutableStateFlow<Suggestions?>(null)
        private var asking: Job? = null
        val suggestions: StateFlow<Suggestions?> = current.asStateFlow()

        fun ask(
            scope: CoroutineScope,
            profile: Profile,
            draft: QueryDraft,
            isManual: Boolean,
        ) {
            asking?.cancel()
            asking =
                scope.launch {
                    val past = logs.log(profile.id).first().past
                    val period = ConsolePeriod.matching(draft.query.value.window) ?: ConsolePeriod.HOUR
                    val request =
                        CompletionRequest(
                            query = draft.expression,
                            cursor = draft.cursor,
                            range = period.rangeAt(clock.instant()),
                            history = past.map { it.expression }.distinct(),
                            isManual = isManual,
                        )
                    current.value = Suggestions(completion.complete(profile, request), isManual)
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
    }
