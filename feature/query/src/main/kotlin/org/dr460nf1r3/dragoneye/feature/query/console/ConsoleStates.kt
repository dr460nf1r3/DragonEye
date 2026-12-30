package org.dr460nf1r3.dragoneye.feature.query.console

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import org.dr460nf1r3.dragoneye.core.query.console.sourceIn
import org.dr460nf1r3.dragoneye.core.queryview.KeptQueries

/** Makes the state of the screen from its parts. */
internal class ConsoleStates(
    private val draft: QueryDraft,
    private val runs: QueryRuns,
    private val search: SuggestionSearch,
    private val kept: KeptQueries,
) {
    fun statesOf(session: ConsoleSession?): Flow<ConsoleState> {
        val profile = session?.profile
        if (profile == null) return flowOf(if (session == null) ConsoleState.Loading else ConsoleState.NoProfile)
        return combine(
            flow = draft.query,
            flow2 = search.suggestions,
            flow3 = runs.result,
            flow4 = kept.state(profile.id),
        ) { query, suggestions, result, kept ->
            ConsoleState.Open(
                query = query,
                period = runs.periodOf(query),
                suggestions = suggestions,
                result = result,
                kept = kept,
                hasSource = query.sourceIn(profile) != null,
            )
        }
    }
}
