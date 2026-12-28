package org.dr460nf1r3.dragoneye.feature.query.console

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.queryview.KeptState

@Immutable
internal sealed interface ConsoleState {
    data object Loading : ConsoleState

    data object NoProfile : ConsoleState

    data class Open(
        /** What the editor and the buttons show. The result can be from another query. */
        val query: ConsoleQuery,
        /** Of the [query] at the current time. */
        val period: TimeRange,
        val suggestions: Suggestions? = null,
        val result: ConsoleResult = ConsoleResult(),
        val kept: KeptState = KeptState(),
    ) : ConsoleState
}
